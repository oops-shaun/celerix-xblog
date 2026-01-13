package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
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
@TableName("sys_user")
public class User  {
// 主键ID@TableId
    private Long id;

// 用户名
    private String userName;
// 昵称
    private String nickName;
// 密码(加密)
    private String password;
// 用户类型(0管理员, 1普通用户)
    private String type;
// 状态(0正常, 1停用)
    private String status;
// 邮箱
    private String email;
// 手机号
    private String phonenumber;
// 性别(0男, 1女, 2未知)
    private String sex;
    // 默认头像
    @TableField(fill = FieldFill.INSERT)
    private String avatar;
// 最后登录IP
    private String loginIp;
// 最后登录时间
    private Date loginDate;
// 创建者
    @TableField(fill= FieldFill.INSERT)
    private Long createBy;
// 创建时间
    @TableField(fill=FieldFill.INSERT)
    private Date createTime;
// 更新者
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Long updateBy;
// 更新时间
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Date updateTime;
// 逻辑删除(0未删, 1已删)
    private Integer delFlag;
// 备注
    private String remark;



}
