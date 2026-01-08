package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateUserInfoDto {
    /**
     * 昵称
     */
    private String nickName;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 性别(0男, 1女, 2未知)
     */
    @Pattern(regexp = "[012]", message = "性别输入不合法")
    private String sex;

    /**
     * 邮箱
     */
    @Email(message = "邮箱格式不正确")
    private String email;
}
