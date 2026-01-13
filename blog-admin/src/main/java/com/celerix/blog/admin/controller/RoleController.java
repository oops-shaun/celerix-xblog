package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.ChangeRoleStatusDto;
import com.celerix.blog.core.domain.dto.ChangeUserStatusDto;
import com.celerix.blog.core.domain.dto.RoleDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.RoleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/role")
@Api(tags = "角色管理")
public class RoleController {

    private final RoleService roleService;

    @GetMapping("/list")
    @ApiOperation(value = "分页查询角色列表")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "pageNum", value = "页号"),
            @ApiImplicitParam(name = "pageSize", value = "每页条数"),
    }
    )
    public ResponseResult<?> list(Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(roleService.list(pageNum, pageSize));
    }
    @GetMapping("{roleId}")
    public ResponseResult<?> roleDetail(@PathVariable Integer roleId) {
        return ResponseResult.okResult(roleService.roleDetail(roleId));
    }

    @PostMapping()
    public ResponseResult<?> addRole(@RequestBody @Validated RoleDto roleDto) {
        return roleService.addRole(roleDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping
    public ResponseResult<?> updateRole(@RequestBody @Validated RoleDto roleDto) {
        return roleService.updateRole(roleDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @DeleteMapping("/{roleIds}")
    public ResponseResult<?> deleteRole(@PathVariable Set<Long> roleIds) {
        return roleService.deleteRole(roleIds)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping("/changeStatus")
    public ResponseResult<?> changeUserStatus(@RequestBody @Validated ChangeRoleStatusDto changeRoleStatusDto) {
        return roleService.changeRoleStatus(changeRoleStatusDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }



}
