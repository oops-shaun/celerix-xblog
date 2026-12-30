package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdatePwdDto {

    @NotBlank(message = "旧密码不能为空")
    @Size(min = 6, max = 50, message = "密码格式不合法")
    private String oldPassword;

    @NotBlank(message = "新密码不能为空")
    @Size(min = 6, max = 50, message = "密码格式不合法")
    private String newPassword;
}