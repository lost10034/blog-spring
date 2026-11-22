package com.example.blog.adapter;

import lombok.Builder;

/**
 * 限流参数:限流 key 语义上恒为 String,统一由 RedisLimitService 内部用 StringCodec.UTF8 编解码。
 *
 * @param window  固定/滑动窗口的时长(秒)
 * @param limit   窗口内允许的最大请求数
 * @param timeOut 等待 Lua 脚本结果的超时(秒)
 * @param destory 限流键的销毁时间(TTL,秒)
 * @param second  窗口秒数:当前 adapter 重载未使用(对应非 adapter 的 fix 重载)
 * @param key     限流 key
 * @param value   限流键写入的值(如验证码/令牌)
 */
@Builder
public record LimitAdapter(int window, int limit, int timeOut, int destory, int second, String key, String value) {}
