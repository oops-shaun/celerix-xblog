package com.celerix.blog.core.domain.dto;

import com.celerix.blog.core.valid.MenuAddGroup;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddMenuDto {

    // 菜单名称
    @NotBlank(message = "菜单名称不能为空", groups = MenuAddGroup.class)
    private String menuName;

    // 父菜单ID（目录/菜单必须有父级，根节点用 0）
    @NotNull(message = "父菜单ID不能为空", groups = MenuAddGroup.class)
    private Long parentId;

    // 显示顺序
    @NotNull(message = "排序号不能为空", groups = MenuAddGroup.class)
    private Integer orderNum;

    // 路由地址：仅 menuType = C（菜单）时必填
    @NotBlank(message = "路由地址不能为空 (菜单类型为 C 时必须填写)", groups = MenuAddGroup.class)
    private String path;

    // 前端组件路径：仅 menuType = C 时必填
    @NotBlank(message = "组件路径不能为空 (菜单类型为 C 时必须填写)", groups = MenuAddGroup.class)
    private String component;

    // 权限标识：仅 menuType = F（按钮）时必填
    private String perms;

    // 菜单类型（M目录 C菜单 F按钮）
    @NotBlank(message = "菜单类型不能为空", groups = MenuAddGroup.class)
    private String menuType;

    // 菜单状态（0显示 1隐藏）
    @NotBlank(message = "显示状态不能为空", groups = MenuAddGroup.class)
    private String visible;

    // 菜单状态（0正常 1停用）
    @NotBlank(message = "菜单状态不能为空", groups = MenuAddGroup.class)
    private String status;

    // 图标：目录类型 M 通常必填
    private String icon;

}
