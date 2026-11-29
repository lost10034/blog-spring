package com.example.blog.adapter;


import lombok.Builder;

/**
 * 缓存命令参数(供 CacheService 使用)。
 *
 * @param key            GET/SET 使用的 key
 * @param value          SET 写入的值
 * @param expireSeconds  SET key value EX 的过期秒数(仅 setWithExpire 使用)
 * @param timeoutSeconds 等待 Redis Future 的超时秒数
 * @param nx             是否追加 NX(仅当 key 不存在才写入),仅 setWithExpire 使用
 * @param keys           DEL 的 varargs key 数组(仅 del 使用)
 * @param values         JSON 写入的数据(仅 setWithExpireJson 使用)
 */
@Builder 
public record CacheAdapter(String key, String value, int expireSeconds, int timeoutSeconds, boolean nx,String[] keys) {
    
}
