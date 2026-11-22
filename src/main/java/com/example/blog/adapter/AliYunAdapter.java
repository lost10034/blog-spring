package com.example.blog.adapter;

import lombok.Builder;

/**
 * 阿里云邮件推送参数。
 *
 * @param template      邮件正文(HTML),对应 SingleSendMailRequest.setHtmlBody
 * @param accountName   阿里云发信账号
 * @param accountType   发信地址类型(阿里云:0=随机地址,1=固定地址)
 * @param ReplyAddress  回复地址;为空或空白时不设置回复地址
 * @param toAddress     收件人地址,同时作为邮箱冷却限流的 key
 * @param forName       发件人别名
 * @param subject       邮件主题
 * @param limitValue    冷却限流写入 Redis 的 value
 */
@Builder 
public record AliYunAdapter(String template,String accountName,int accountType,String ReplyAddress,String toAddress,String forName,String subject,String limitValue) {
}