package com.example.blog.service.filter;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.example.blog.adapter.CuckooFilterServiceAdapter;
import com.example.blog.enums.CuckooCommand;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.output.CommandOutput;
import io.lettuce.core.output.IntegerListOutput;
import io.lettuce.core.output.IntegerOutput;
import io.lettuce.core.output.NestedMultiOutput;
import io.lettuce.core.output.StatusOutput;
import io.lettuce.core.protocol.CommandArgs;
import io.lettuce.core.protocol.ProtocolKeyword;
import jakarta.annotation.PreDestroy;

/**
 * 布谷鸟过滤器命令封装:方法名与 {@link CuckooCommand} 中的命令一一对应,
 * 统一用 Lettuce 的 dispatch 派发自定义模块命令,并带超时降级。
 * 写法参考 {@link BloomFilterService}(布隆过滤器)。
 */
@Service
public class CuckooFilterService {
    private static final Logger logger = LoggerFactory.getLogger(CuckooFilterService.class);

    /** 应用生命周期内复用的长连接:Lettuce 连接线程安全,断线由 autoReconnect 自动恢复 */
    private final StatefulRedisConnection<String, String> connection;
    private final RedisAsyncCommands<String, String> async;

    CuckooFilterService(@Qualifier("asyncClient") RedisClient redisClient) {
        this.connection = redisClient.connect(StringCodec.UTF8);
        this.async = connection.async();
    }

    @PreDestroy
    void shutdown() {
        connection.close();
    }

    /** CF.RESERVE key capacity [BUCKETSIZE b] [MAXITERATIONS n] [EXPANSION e] */
    public Optional<String> cfReserve(CuckooFilterServiceAdapter adapter) {
        if (adapter.capacity() <= 0) {
            throw new IllegalArgumentException("CF.RESERVE 的 capacity 必须大于 0");
        }
        CommandArgs<String, String> args = new CommandArgs<>(StringCodec.UTF8)
                .addKey(adapter.key())
                .add(adapter.capacity());
        if (adapter.bucketSize() > 0) {
            args.add("BUCKETSIZE").add((long) adapter.bucketSize());
        }
        if (adapter.maxIterations() > 0) {
            args.add("MAXITERATIONS").add((long) adapter.maxIterations());
        }
        if (adapter.expansion() > 0) {
            args.add("EXPANSION").add((long) adapter.expansion());
        }
        return execute(CuckooCommand.CF_RESERVE, new StatusOutput<>(StringCodec.UTF8), args, adapter.timeoutSeconds());
    }

    /** CF.ADD key item -> 1(成功);过滤器满时报错 */
    public Optional<Long> cfAdd(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_ADD, new IntegerOutput<>(StringCodec.UTF8), singleArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.ADDNX key item -> 1(新增)/0(已存在) */
    public Optional<Long> cfAddNx(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_ADDNX, new IntegerOutput<>(StringCodec.UTF8), singleArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.INSERT key [CAPACITY n] [NOCREATE] ITEMS item [item ...] -> [1/-1, ...] */
    public Optional<List<Long>> cfInsert(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_INSERT, new IntegerListOutput<>(StringCodec.UTF8), insertArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.INSERTNX key [CAPACITY n] [NOCREATE] ITEMS item [item ...] -> [1/0/-1, ...] */
    public Optional<List<Long>> cfInsertNx(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_INSERTNX, new IntegerListOutput<>(StringCodec.UTF8), insertArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.EXISTS key item -> 1(可能存在)/0(一定不存在) */
    public Optional<Long> cfExists(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_EXISTS, new IntegerOutput<>(StringCodec.UTF8), singleArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.MEXISTS key item [item ...] -> [1/0, ...] */
    public Optional<List<Long>> cfMExists(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_MEXISTS, new IntegerListOutput<>(StringCodec.UTF8), multiArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.COUNT key item -> 近似出现次数(可能偏高,不会偏低) */
    public Optional<Long> cfCount(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_COUNT, new IntegerOutput<>(StringCodec.UTF8), singleArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.DEL key item -> 1(删除一个实例)/0(未找到) */
    public Optional<Long> cfDel(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_DEL, new IntegerOutput<>(StringCodec.UTF8), singleArgs(adapter), adapter.timeoutSeconds());
    }

    /**
     * CF.INFO key -> Size / Number of buckets / Number of filters /
     * Number of items inserted / Number of items deleted / Bucket size /
     * Expansion rate / Max iterations 的名称-值对。
     * 当前 RedisClient 为默认 RESP2,返回扁平数组;RESP3 下返回 map,需改用 MapOutput。
     */
    public Optional<List<Object>> cfInfo(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_INFO, new NestedMultiOutput<>(StringCodec.UTF8), keyArgs(adapter), adapter.timeoutSeconds());
    }

    /** CF.COMPACT key -> OK(迁移并释放空子过滤器,回收内存) */
    public Optional<String> cfCompact(CuckooFilterServiceAdapter adapter) {
        return execute(CuckooCommand.CF_COMPACT, new StatusOutput<>(StringCodec.UTF8), keyArgs(adapter), adapter.timeoutSeconds());
    }

    /** 单元素命令:取 items[0] */
    private static CommandArgs<String, String> singleArgs(CuckooFilterServiceAdapter adapter) {
        String[] items = adapter.items();
        if (items == null || items.length == 0) {
            throw new IllegalArgumentException("items 至少需要一个元素");
        }
        return new CommandArgs<>(StringCodec.UTF8).addKey(adapter.key()).addValue(items[0]);
    }

    /** 批量命令:把所有 items 作为 item [item ...] 追加(无 ITEMS 关键字) */
    private static CommandArgs<String, String> multiArgs(CuckooFilterServiceAdapter adapter) {
        String[] items = adapter.items();
        if (items == null || items.length == 0) {
            throw new IllegalArgumentException("items 至少需要一个元素");
        }
        return new CommandArgs<>(StringCodec.UTF8).addKey(adapter.key()).addValues(items);
    }

    /** CF.INSERT / CF.INSERTNX:key [CAPACITY n] [NOCREATE] ITEMS item [item ...] */
    private static CommandArgs<String, String> insertArgs(CuckooFilterServiceAdapter adapter) {
        String[] items = adapter.items();
        if (items == null || items.length == 0) {
            throw new IllegalArgumentException("items 至少需要一个元素");
        }
        // CAPACITY 是"不存在就创建并指定容量",NOCREATE 是"不存在就别创建",语义互斥
        if (adapter.noCreate() && adapter.capacity() > 0) {
            throw new IllegalArgumentException("NOCREATE 与 CAPACITY 不能同时使用");
        }
        CommandArgs<String, String> args = new CommandArgs<>(StringCodec.UTF8).addKey(adapter.key());
        if (adapter.capacity() > 0) {
            args.add("CAPACITY").add(adapter.capacity());
        }
        if (adapter.noCreate()) {
            args.add("NOCREATE");
        }
        return args.add("ITEMS").addValues(items);
    }

    private static CommandArgs<String, String> keyArgs(CuckooFilterServiceAdapter adapter) {
        return new CommandArgs<>(StringCodec.UTF8).addKey(adapter.key());
    }

    /** 自定义模块命令派发:Lettuce 7.x 的 dispatch 必须显式提供 CommandOutput 才能解码回复 */
    private <T> Optional<T> execute(ProtocolKeyword command,
                                    CommandOutput<String, String, T> output,
                                    CommandArgs<String, String> args,
                                    int timeoutSeconds) {
        return await(timeoutSeconds, async.dispatch(command, output, args));
    }

    /** 超时/中断/执行失败统一降级为 Optional.empty() 并记日志 */
    private <T> Optional<T> await(int timeoutSeconds, RedisFuture<T> future) {
        try {
            return Optional.ofNullable(future.get(timeoutSeconds, TimeUnit.SECONDS));
        } catch (TimeoutException e) {
            logger.warn("Redis 命令在 {} 秒内未响应,按未命中处理", timeoutSeconds, e);
            return Optional.empty();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("等待 Redis 响应期间线程被中断,按未命中处理", e);
            return Optional.empty();
        } catch (ExecutionException e) {
            logger.warn("Redis 命令执行失败,按未命中处理", e);
            return Optional.empty();
        }
    }
}
