package com.example.blog.adapter;

/**
 * 布隆过滤器命令参数(供 BloomFilterService 使用)。
 *
 * @param key            过滤器 key
 * @param items          元素数组:单元素命令(BF.ADD/BF.EXISTS)取第一个,批量命令(BF.MADD/BF.MEXISTS)取全部
 * @param errorRate      BF.RESERVE 的期望误判率(0~1,如 0.001 表示 0.1%)
 * @param capacity       BF.RESERVE 的预计容量
 * @param timeoutSeconds 等待 Redis 响应的超时秒数
 * @param expansion      扩容倍率,大于 0 时才追加 EXPANSION;与 nonScaling 互斥
 * @param nonScaling     是否使用 NONSCALING(达到容量后不扩容,直接报错)
 * @param noCreate       BF.INSERT 专用:key 不存在时不自动创建,与 capacity/errorRate > 0 互斥
 */
public record BloomFilterServiceAdapter (String key,String[] items,double errorRate,long capacity,int timeoutSeconds,int expansion,boolean nonScaling,boolean noCreate) {
    
}
