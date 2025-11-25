package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AdminLoginDto {

    @NotBlank(message = "账号不能为空")
    private String userName;

    @NotBlank(message = "密码不能为空")
    private String password;

    // --- 后台特有的字段 ---

//    @NotBlank(message = "验证码不能为空")
//    private String code; // 图形验证码的值 (例如: xy7z)
//
//    @NotBlank(message = "验证码UUID不能为空")
//    private String uuid; // 获取验证码时返回的 uuid (用于去 Redis 查答案)
}
