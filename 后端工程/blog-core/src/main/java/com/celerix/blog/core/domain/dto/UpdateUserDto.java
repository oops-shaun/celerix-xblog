package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

@Data
public class UpdateUserDto {

    @NotNull(message = "用户ID不能为空")
    private Long id;

    // 【新增】接收前端传来的用户名
    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 40, message = "密码长度需在4-40位之间")
    private String userName;

    @NotBlank(message = "昵称不能为空")
    private String nickName;

    @Size(min = 6, max = 50, message = "密码长度需在6-50位之间")
    private String password;

    /** 邮箱格式校验，可为空 */
    @Email(message = "邮箱格式不正确")
    private String email;

    /** 手机号可为空，但必须符合正确格式 */
    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phonenumber;

    /** 状态必须为 0 或 1，可为空 */
    @Pattern(regexp = "^$|0|1", message = "用户状态必须为 0 或 1")
    private String status;

    /** 性别必须为 0/1/2，可为空 */
    @Pattern(regexp = "^$|0|1|2", message = "性别只能为 0（男） 1（女） 2（未知）")
    private String sex;

    private String avatar;

    /** 可选角色列表，可为空（表示不变），空列表表示清空角色 */
    private List<Long> roleIds;
}
