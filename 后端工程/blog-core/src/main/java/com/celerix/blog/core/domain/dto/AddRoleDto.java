package com.celerix.blog.core.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.util.List;

@Data
public class AddRoleDto {

    @NotBlank(message = "角色名称不能为空")
    private String roleName;

    @NotBlank(message = "权限字符不能为空")
    private String roleKey;

    @NotNull(message = "显示顺序不能为空")
    private Integer roleSort;

    @Pattern(regexp = "0|1", message = "角色状态必须为 0 或 1")
    private String status;

    private String remark;

    /** 分配菜单 ID 列表 */
    @NotNull(message = "角色必须至少分配一个权限菜单")
    private List<Long> menuIds;
}
