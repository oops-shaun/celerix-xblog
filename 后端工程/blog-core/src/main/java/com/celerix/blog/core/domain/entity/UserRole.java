package com.celerix.blog.core.domain.entity;


import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 用户和角色关联表(UserRole)表实体类
 *
 * @author celerix
 * @since 2026-01-13 15:04:02
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_user_role")
@Schema(name = "用户角色实体表")
public class UserRole  {
// 用户ID@TableId
    private Long userId;
// 角色ID@TableId
    private Long roleId;




}
