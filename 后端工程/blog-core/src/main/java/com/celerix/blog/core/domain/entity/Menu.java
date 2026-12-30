package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.experimental.Accessors;

/**
 * 菜单权限表(Menu)表实体类
 *
 * @author celerix
 * @since 2025-11-27 22:01:06
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_menu")
@Accessors(chain = true)
@Schema(name = "菜单实体表")
public class Menu  {
// 菜单ID@TableId
    private Long id;

// 菜单名称
    private String menuName;
// 父菜单ID
    private Long parentId;
// 显示顺序
    private Integer orderNum;
// 路由地址
    private String path;
// 组件路径
    private String component;
// 是否外链(0是, 1否)
    private Integer isFrame;
// 类型(M目录, C菜单, F按钮)
    private String menuType;
// 显示状态(0显示, 1隐藏)
    private String visible;
// 菜单状态(0正常, 1停用)
    private String status;
// 权限标识(如: system:user:list)
    private String perms;
// 图标
    private String icon;
    @TableField(fill= FieldFill.INSERT)
    private Long createBy;
    @TableField(fill=FieldFill.INSERT)
    private Date createTime;
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Long updateBy;
    @TableField(fill=FieldFill.INSERT_UPDATE)
    private Date updateTime;

    private Integer delFlag;

    private String remark;

    @TableField(exist = false)
    private Set<Menu> children;

}
