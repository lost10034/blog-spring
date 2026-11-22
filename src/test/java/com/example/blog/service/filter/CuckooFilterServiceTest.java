package com.example.blog.service.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.example.blog.adapter.CuckooFilterServiceAdapter;
import com.example.blog.enums.CuckooCommand;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.output.CommandOutput;
import io.lettuce.core.protocol.CommandArgs;
import io.lettuce.core.protocol.ProtocolKeyword;

/** 验证 CuckooFilterService 派发的命令名与参数拼装,不依赖真实 Redis。 */
@SuppressWarnings({ "rawtypes", "unchecked" })
class CuckooFilterServiceTest {

    private RedisAsyncCommands<String, String> async;
    private CuckooFilterService service;

    @BeforeEach
    void setUp() {
        RedisClient redisClient = mock(RedisClient.class);
        StatefulRedisConnection<String, String> connection = mock(StatefulRedisConnection.class);
        async = mock(RedisAsyncCommands.class);
        when(redisClient.connect(StringCodec.UTF8)).thenReturn(connection);
        when(connection.async()).thenReturn(async);
        service = new CuckooFilterService(redisClient);
    }

    /** 桩掉 dispatch 并返回给定结果,同时捕获 CommandArgs */
    private ArgumentCaptor<CommandArgs> stubDispatch(ProtocolKeyword command, Object result) {
        RedisFuture future = mock(RedisFuture.class);
        try {
            when(future.get(anyLong(), eq(TimeUnit.SECONDS))).thenReturn(result);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        ArgumentCaptor<CommandArgs> captor = ArgumentCaptor.forClass(CommandArgs.class);
        when(async.dispatch(eq(command), any(CommandOutput.class), captor.capture())).thenReturn(future);
        return captor;
    }

    @Test
    void cfReserveBuildsCapacityAndTuningArgs() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(CuckooCommand.CF_RESERVE, "OK");

        service.cfReserve(new CuckooFilterServiceAdapter("cf", null, 1000, 1, 4, 30, 2, false));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<cf> 1000 BUCKETSIZE 4 MAXITERATIONS 30 EXPANSION 2");
    }

    @Test
    void cfInsertBuildsCapacityAndItems() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(CuckooCommand.CF_INSERT, List.of(1L, 1L));

        service.cfInsert(new CuckooFilterServiceAdapter("cf", new String[] { "a", "b" }, 1000, 1, 0, 0, 0, false));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<cf> CAPACITY 1000 ITEMS value<a> value<b>");
    }

    @Test
    void cfInsertNxBuildsNoCreateArgs() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(CuckooCommand.CF_INSERTNX, List.of(1L));

        service.cfInsertNx(new CuckooFilterServiceAdapter("cf", new String[] { "a" }, 0, 1, 0, 0, 0, true));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<cf> NOCREATE ITEMS value<a>");
    }

    @Test
    void insertRejectsNoCreateTogetherWithCapacity() {
        CuckooFilterServiceAdapter adapter = new CuckooFilterServiceAdapter(
                "cf", new String[] { "a" }, 1000, 1, 0, 0, 0, true);

        assertThatThrownBy(() -> service.cfInsert(adapter))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NOCREATE 与 CAPACITY 不能同时使用");
    }

    @Test
    void singleAndMultiCommandsBuildExpectedArgs() {
        ArgumentCaptor<CommandArgs> single = stubDispatch(CuckooCommand.CF_ADD, 1L);
        service.cfAdd(new CuckooFilterServiceAdapter("cf", new String[] { "a", "b" }, 0, 1, 0, 0, 0, false));
        assertThat(single.getValue().toCommandString()).isEqualTo("key<cf> value<a>");

        // 重新桩掉不同命令(dispatch 的 eq 匹配不同命令)
        ArgumentCaptor<CommandArgs> multi = stubDispatch(CuckooCommand.CF_MEXISTS, List.of(1L, 0L));
        service.cfMExists(new CuckooFilterServiceAdapter("cf", new String[] { "a", "b" }, 0, 1, 0, 0, 0, false));
        assertThat(multi.getValue().toCommandString()).isEqualTo("key<cf> value<a> value<b>");
    }

    @Test
    void keyOnlyCommandsBuildExpectedArgs() {
        ArgumentCaptor<CommandArgs> info = stubDispatch(CuckooCommand.CF_INFO, List.of());
        service.cfInfo(new CuckooFilterServiceAdapter("cf", null, 0, 1, 0, 0, 0, false));
        assertThat(info.getValue().toCommandString()).isEqualTo("key<cf>");

        ArgumentCaptor<CommandArgs> compact = stubDispatch(CuckooCommand.CF_COMPACT, "OK");
        service.cfCompact(new CuckooFilterServiceAdapter("cf", null, 0, 1, 0, 0, 0, false));
        assertThat(compact.getValue().toCommandString()).isEqualTo("key<cf>");
    }
}
