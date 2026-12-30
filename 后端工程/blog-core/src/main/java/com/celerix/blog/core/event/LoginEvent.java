package com.celerix.blog.core.event;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginEvent {
    private String username;
    private String status; // 0成功 1失败
    private String msg;
    private String ip;
    private String userAgentString; // 原始 UA 字符串
}