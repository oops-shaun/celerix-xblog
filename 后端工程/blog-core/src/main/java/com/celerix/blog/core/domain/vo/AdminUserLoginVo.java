package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserLoginVo {
    private String token;
    // 企业级做法：返回 token 头，方便前端拼接
    private String tokenHead;
}
