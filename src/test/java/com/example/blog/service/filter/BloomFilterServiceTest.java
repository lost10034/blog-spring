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

import com.example.blog.adapter.BloomFilterServiceAdapter;
import com.example.blog.enums.BloomCommand;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisFuture;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.api.async.RedisAsyncCommands;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.output.CommandOutput;
import io.lettuce.core.protocol.CommandArgs;
import io.lettuce.core.protocol.ProtocolKeyword;

/** 验证 BloomFilterService 派发的命令名与参数拼装,不依赖真实 Redis。 */
@SuppressWarnings({ "rawtypes", "unchecked" })
class BloomFilterServiceTest {

    private RedisAsyncCommands<String, String> async;
    private BloomFilterService service;

    @BeforeEach
    void setUp() {
        RedisClient redisClient = mock(RedisClient.class);
        StatefulRedisConnection<String, String> connection = mock(StatefulRedisConnection.class);
        async = mock(RedisAsyncCommands.class);
        when(redisClient.connect(StringCodec.UTF8)).thenReturn(connection);
        when(connection.async()).thenReturn(async);
        service = new BloomFilterService(redisClient);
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
    void bfReserveStillBuildsExpectedArgs() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(BloomCommand.BF_RESERVE, "OK");

        service.bfReserve(new BloomFilterServiceAdapter("bf", null, 0.01, 1000, 1, 2, false, false));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<bf> 0.01 1000 EXPANSION 2");
    }

    @Test
    void bfInsertBuildsCapacityErrorExpansionArgs() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(BloomCommand.BF_INSERT, List.of(1L, 1L));

        service.bfInsert(new BloomFilterServiceAdapter(
                "bf", new String[] { "a", "b" }, 0.01, 1000, 1, 2, false, false));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<bf> CAPACITY 1000 ERROR 0.01 EXPANSION 2 ITEMS value<a> value<b>");
    }

    @Test
    void bfInsertBuildsNoCreateAndNonScalingArgs() {
        ArgumentCaptor<CommandArgs> captor = stubDispatch(BloomCommand.BF_INSERT, List.of(1L));

        service.bfInsert(new BloomFilterServiceAdapter(
                "bf", new String[] { "a" }, 0, 0, 1, 0, true, true));

        assertThat(captor.getValue().toCommandString())
                .isEqualTo("key<bf> NOCREATE NONSCALING ITEMS value<a>");
    }

    @Test
    void bfInsertRejectsConflictingOptions() {
        assertThatThrownBy(() -> service.bfInsert(new BloomFilterServiceAdapter(
                "bf", new String[] { "a" }, 0, 1000, 1, 0, false, true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NOCREATE 与 CAPACITY/ERROR 不能同时使用");

        assertThatThrownBy(() -> service.bfInsert(new BloomFilterServiceAdapter(
                "bf", new String[] { "a" }, 0.01, 0, 1, 0, false, true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NOCREATE 与 CAPACITY/ERROR 不能同时使用");

        assertThatThrownBy(() -> service.bfInsert(new BloomFilterServiceAdapter(
                "bf", new String[] { "a" }, 0, 0, 1, 2, true, false)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NONSCALING 与 EXPANSION 不能同时使用");
    }

    @Test
    void keyOnlyCommandsBuildExpectedArgs() {
        ArgumentCaptor<CommandArgs> info = stubDispatch(BloomCommand.BF_INFO, List.of());
        service.bfInfo(new BloomFilterServiceAdapter("bf", null, 0, 0, 1, 0, false, false));
        assertThat(info.getValue().toCommandString()).isEqualTo("key<bf>");

        ArgumentCaptor<CommandArgs> card = stubDispatch(BloomCommand.BF_CARD, 3L);
        service.bfCard(new BloomFilterServiceAdapter("bf", null, 0, 0, 1, 0, false, false));
        assertThat(card.getValue().toCommandString()).isEqualTo("key<bf>");
    }
}
