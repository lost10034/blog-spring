package com.example.blog.adapter;

import com.sendcloud.sdk.model.TextContent.ScContentType;

import lombok.Builder;
/**
 * SendCloud 邮件发送参数(字段名保留原有拼写以兼容调用方)。
 *
 * @param address    收件人地址,同时作为邮箱冷却限流的 key
 * @param sendAddres 发件人地址(setFrom)
 * @param template   邮件正文内容(content.setText)
 * @param formName   发件人名称(setFromName)
 * @param subject    邮件主题
 * @param conteType  正文内容类型(ScContentType,content.setContent_type)
 * @param text       预留字段:当前发送逻辑未使用,正文实际取自 template
 * @param limitValue 冷却限流写入 Redis 的 value
 */
@Builder 
public record SendCloudAdapter(String address,String sendAddres,String template,String formName,String subject,ScContentType conteType,
    String text,String limitValue
 ) {
}
 