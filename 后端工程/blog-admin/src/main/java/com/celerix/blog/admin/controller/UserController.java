package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddUserDto;
import com.celerix.blog.core.domain.dto.ChangeUserStatusDto;
import com.celerix.blog.core.domain.dto.UpdatePwdDto;
import com.celerix.blog.core.domain.dto.UpdateUserDto;
import com.celerix.blog.core.domain.dto.UpdateUserInfoDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/user")
@Tag(name = "用户管理", description = "系统用户的增删改查及状态管理")
public class UserController {

    private final UserService userService;

    @Operation(
            summary = "分页查询用户列表",
            description = "支持按用户名和状态筛选系统用户"
    )
    @GetMapping("/list")
    public ResponseResult<?> list(
            @Parameter(description = "页号", required = true) @RequestParam Integer pageNum,
            @Parameter(description = "每页条数", required = true) @RequestParam Integer pageSize,
            @Parameter(description = "用户名（模糊查询）") @RequestParam(required = false) String userName,
            @Parameter(description = "账号状态：0正常 1停用") @RequestParam(required = false) String status
    ) {
        return ResponseResult.okResult(userService.list(pageNum, pageSize, userName, status));
    }

    @Operation(
            summary = "查询用户详情",
            description = "根据用户ID获取完整用户信息"
    )
    @GetMapping("/{userId}")
    public ResponseResult<?> userDetail(
            @Parameter(description = "用户ID", required = true) @PathVariable Long userId
    ) {
        return ResponseResult.okResult(userService.userDetail(userId));
    }

    @Operation(
            summary = "新增用户",
            description = "添加系统用户，用户名不可重复"
    )
    @PostMapping
    public ResponseResult<?> addUser(
            @Parameter(description = "新增用户的数据结构", required = true)
            @RequestBody @Validated AddUserDto addUserDto
    ) {
        return userService.addUser(addUserDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "修改用户信息",
            description = "根据用户ID更新用户资料"
    )
    @PutMapping
    public ResponseResult<?> updateUser(
            @Parameter(description = "更新后的用户数据结构", required = true)
            @RequestBody @Validated UpdateUserDto updateUserDto
    ) {
        return userService.updateUser(updateUserDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "批量删除用户",
            description = "根据用户ID集合删除多个用户"
    )
    @DeleteMapping("/{userIds}")
    public ResponseResult<?> deleteUser(
            @Parameter(description = "用户ID集合，以逗号分隔", required = true)
            @PathVariable Set<Long> userIds
    ) {
        return userService.deleteUser(userIds)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(
            summary = "修改用户状态",
            description = "启用或禁用用户账号"
    )
    @PutMapping("/changeStatus")
    public ResponseResult<?> changeUserStatus(
            @Parameter(description = "状态变更对象", required = true)
            @RequestBody @Validated ChangeUserStatusDto changeUserStatusDto
    ) {
        return userService.changeUserStatus(changeUserStatusDto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "获取当前登录用户个人信息")
    @GetMapping("/profile")
    public ResponseResult<?> profile() {
        return ResponseResult.okResult(userService.userInfo());
    }

    @Operation(summary = "修改当前登录用户个人信息")
    @PutMapping("/profile")
    public ResponseResult<?> updateProfile(@RequestBody @Validated UpdateUserInfoDto dto) {
        return userService.updateUserInfo(dto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @Operation(summary = "修改当前登录用户密码")
    @PutMapping("/profile/password")
    public ResponseResult<?> updatePassword(@RequestBody @Validated UpdatePwdDto dto) {
        return userService.updatePassword(dto)
                ? ResponseResult.okResult()
                : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
