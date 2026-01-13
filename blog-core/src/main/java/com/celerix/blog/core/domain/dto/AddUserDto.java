package com.celerix.blog.core.domain.dto;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

/**
 * 用户表(User)表实体类
 *
 * @author celerix
 * @since 2025-11-21 22:34:12
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddUserDto {
// 用户名
@NotBlank(message = "用户名不能为空")
    private String userName;
// 昵称
@NotBlank(message = "昵称不能为空")
    private String nickName;
// 密码(加密)
@NotBlank(message = "密码不能为空")
    private String password;
// 状态(0正常, 1停用)
    private String status;
// 邮箱
@Email(message = "邮箱格式不正确")
    private String email;
// 手机号
    private String phonenumber;
// 性别(0男, 1女, 2未知)
    private String sex;
// 备注
    private String remark;

    /** 用户角色 ID 列表 */
    @NotNull(message = "角色不能为空")
    private List<Long> roleIds;

}
