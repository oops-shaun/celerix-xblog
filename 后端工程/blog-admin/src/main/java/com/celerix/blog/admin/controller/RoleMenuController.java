package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.service.RoleMenuService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/role")
@Tag(name = "角色菜单管理", description = "角色权限菜单树相关接口")
public class RoleMenuController {

    private final RoleMenuService roleMenuService;

    @Operation(
            summary = "获取指定角色的菜单权限树",
            description = "修改角色时调用，用于勾选该角色已有的权限"
    )
    @GetMapping("/roleMenuTreeSelect/{id}")
    public ResponseResult<?> roleMenuTreeSelect(
            @Parameter(description = "角色ID", required = true)
            @PathVariable Long id
    ) {
        return ResponseResult.okResult(roleMenuService.roleMenuTreeSelect(id));
    }
}
