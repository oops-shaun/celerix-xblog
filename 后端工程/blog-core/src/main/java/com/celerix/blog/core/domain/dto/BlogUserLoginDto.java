package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class BlogUserLoginDto {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度错误")
    private String userName;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 50, message = "密码格式不合法")
    private String passWord;

    // 前台可能以后会加：滑动验证码 token
    // private String sliderToken;
}
