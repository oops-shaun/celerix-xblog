package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.ChangeRoleStatusDto;
import com.celerix.blog.core.domain.dto.RoleDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.RoleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/role")
@Tag(name = "角色管理", description = "角色增删改查及状态管理接口")
public class RoleController {

    private final RoleService roleService;

    @Operation(
            summary = "分页查询角色列表",
            description = "根据页号与每页条数分页获取角色列表"
    )
    @GetMapping("/list")
    public ResponseResult<?> list(
            @Parameter(description = "页号", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页条数", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "角色名（模糊查询）") @RequestParam(required = false) String name,
            @Parameter(description = "分类状态：0正常 1禁用") @RequestParam(required = false) String status
    ) {
        return ResponseResult.okResult(roleService.list(pageNum, pageSize, name, status));
    }

    @Operation(
            summary = "获取角色详细信息",
            description = "根据角色ID获取角色的完整配置，包括权限列表"
    )
    @GetMapping("/{roleId}")
    public ResponseResult<?> roleDetail(
            @Parameter(description = "角色ID", required = true) @PathVariable Integer roleId
    ) {
        return ResponseResult.okResult(roleService.roleDetail(roleId));
    }

    @Operation(
            summary = "新增角色",
            description = "创建一个新的角色及其关联的权限菜单"
    )
    @PostMapping
    public ResponseResult<?> addRole(
            @Parameter(description = "角色数据", required = true)
            @RequestBody @Validated RoleDto roleDto
    ) {
        return roleService.addRole(roleDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "修改角色",
            description = "更新角色信息及其关联的权限菜单"
    )
    @PutMapping
    public ResponseResult<?> updateRole(
            @Parameter(description = "角色数据", required = true)
            @RequestBody @Validated RoleDto roleDto
    ) {
        return roleService.updateRole(roleDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "删除角色",
            description = "支持批量删除角色，传入多个角色ID"
    )
    @DeleteMapping("/{roleIds}")
    public ResponseResult<?> deleteRole(
            @Parameter(description = "角色ID集合", required = true)
            @PathVariable Set<Long> roleIds
    ) {
        return roleService.deleteRole(roleIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "修改角色状态",
            description = "修改角色启用/禁用状态"
    )
    @PutMapping("/changeStatus")
    public ResponseResult<?> changeUserStatus(
            @Parameter(description = "角色状态修改数据", required = true)
            @RequestBody @Validated ChangeRoleStatusDto changeRoleStatusDto
    ) {
        return roleService.changeRoleStatus(changeRoleStatusDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
}
