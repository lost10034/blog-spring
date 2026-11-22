package com.example.blog.adapter;

/**
 * 布谷鸟过滤器命令参数(参考 {@link BloomFilterServiceAdapter})。
 *
 * @param key            过滤器 key
 * @param items          元素列表,单元素命令取 items[0]
 * @param capacity       CF.RESERVE 必填(>0);CF.INSERT/INSERTNX 中 >0 才追加 CAPACITY
 * @param timeoutSeconds 等待 Redis 响应的超时秒数
 * @param bucketSize     每桶槽位数,0 表示省略(模块默认 2)
 * @param maxIterations  冲突时最大重定位次数,0 表示省略(模块默认 20)
 * @param expansion      扩容倍率,0 表示省略(模块默认 1)
 * @param noCreate       key 不存在时不自动创建,与 capacity > 0 互斥
 */
public record CuckooFilterServiceAdapter(
        String key,
        String[] items,
        long capacity,
        int timeoutSeconds,
        int bucketSize,
        int maxIterations,
        int expansion,
        boolean noCreate) {
}
