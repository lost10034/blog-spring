package com.example.blog.adapter;

import java.util.Map;

import lombok.Builder;

/**
 * JWT 生成参数(供 JwtService 使用)。
 *
 * @param id    用户标识,作为 JWT subject;刷新令牌时同时作为限流 key
 * @param millis 有效期(毫秒),expiration = 当前时间 + millis
 * @param claim  自定义 claims,通过 Jwts.builder().claims() 写入
 */
@Builder 
public record JwtAdapter (String id,int millis,Map<String,Object> claim) {
    
}
