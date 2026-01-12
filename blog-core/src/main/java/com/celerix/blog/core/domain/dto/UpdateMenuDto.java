package com.celerix.blog.core.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜单权限表(Menu)表实体类
 *
 * @author makejava
 * @since 2025-10-29 19:49:02
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateMenuDto {
//菜单ID@TableId
    private Long id;

//菜单名称
    private String menuName;
//父菜单ID
    private Long parentId;
//显示顺序
    private Integer orderNum;
//路由地址
    private String path;

    // 组件路径
    private String component;
    // 权限标识(如: system:user:list)
    private String perms;

//菜单类型（M目录 C菜单 F按钮）
    private String menuType;
//菜单状态（0显示 1隐藏）
    private String visible;
//菜单状态（0正常 1停用）
    private String status;
//菜单图标
    private String icon;
//备注
    private String remark;


}
