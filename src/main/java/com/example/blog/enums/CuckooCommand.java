package com.example.blog.enums;

import java.nio.charset.StandardCharsets;

import io.lettuce.core.protocol.ProtocolKeyword;

/**
 * 布谷鸟过滤器(RedisBloom / Redis 8 内置)命令关键字。
 * 注意:CF.MADD 不是合法命令,批量添加应使用 CF.INSERT / CF.INSERTNX。
 */
public enum CuckooCommand implements ProtocolKeyword {
    CF_RESERVE("CF.RESERVE"),
    CF_ADD("CF.ADD"),
    CF_ADDNX("CF.ADDNX"),
    CF_INSERT("CF.INSERT"),
    CF_INSERTNX("CF.INSERTNX"),
    CF_EXISTS("CF.EXISTS"),
    CF_MEXISTS("CF.MEXISTS"),
    CF_COUNT("CF.COUNT"),
    CF_DEL("CF.DEL"),
    CF_INFO("CF.INFO"),
    CF_COMPACT("CF.COMPACT");

    private final byte[] bytes;
    private final String command;

    CuckooCommand(String name) {
        this.command = name;
        this.bytes = name.getBytes(StandardCharsets.US_ASCII);
    }

    @Override public byte[] getBytes() { return bytes; }
    @Override public String toString() { return command; }
}
