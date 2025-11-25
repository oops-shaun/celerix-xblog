package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class BlogUserLoginDto {

    @NotBlank(message = "用户名不能为空")
    private String userName;

    @NotBlank(message = "密码不能为空")
    private String password;

    // 前台可能以后会加：滑动验证码 token
    // private String sliderToken;
}
