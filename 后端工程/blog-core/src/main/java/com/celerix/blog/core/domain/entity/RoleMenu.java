package com.celerix.blog.core.domain.entity;


import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 角色和菜单关联表(RoleMenu)表实体类
 *
 * @author celerix
 * @since 2026-01-13 14:52:42
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_role_menu")
@Schema(name = "角色菜单实体表")
public class RoleMenu  {
// 角色ID@TableId
    private Long roleId;
// 菜单ID@TableId
    private Long menuId;

}
