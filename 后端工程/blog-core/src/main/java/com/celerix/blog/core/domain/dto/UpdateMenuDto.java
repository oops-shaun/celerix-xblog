package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜单权限表(Menu)表实体类
 *
 * @author makejava
 * @since 2025-10-29 19:49:02
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateMenuDto {

    @NotNull(message = "菜单ID不能为空")
    private Long id;

    @NotBlank(message = "菜单名称不能为空")
    private String menuName;

    private Long parentId;

    @NotNull(message = "显示顺序不能为空")
    private Integer orderNum;

    /** C类型菜单时必填 */
    private String path;

    /** C类型菜单时必填 */
    private String component;

    /** F类型按钮时必填 */
    private String perms;

    /** M目录 / C菜单 / F按钮 */
    @Pattern(regexp = "M|C|F", message = "菜单类型必须为 M/C/F")
    private String menuType;

    /** 显示状态（0显示 1隐藏） */
    @Pattern(regexp = "0|1", message = "显示状态必须为 0 或 1")
    private String visible;

    /** 菜单状态（0正常 1停用） */
    @Pattern(regexp = "0|1", message = "菜单状态必须为 0 或 1")
    private String status;

    private String icon;

    private String remark;
}

