package com.celerix.blog.admin.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.service.AdminLoginService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Tag(name = "后台登录", description = "后台用户登录 / 权限 / 路由 / 注销接口")
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminLoginController {

    private final AdminLoginService adminLoginService;

    @PostMapping("/login")
    @SystemLog(businessName = "后台登录")
    @Operation(
            summary = "后台登录",
            description = "用户输入用户名和密码登录系统，成功后返回 JWT Token"
    )
    public ResponseResult<?> login(
            @Validated @RequestBody AdminUserLoginDto loginDto
    ) {
        return ResponseResult.okResult(adminLoginService.login(loginDto));
    }

    @GetMapping("/userPerms")
    @SystemLog(businessName = "获取登录用户权限信息")
    @Operation(
            summary = "获取当前登录用户的权限信息",
            description = "返回当前用户具有的角色集合、权限标识集合"
    )
    public ResponseResult<?> getUserPerms() {
        return ResponseResult.okResult(adminLoginService.getUserPerms());
    }

    @GetMapping("/userRouters")
    @SystemLog(businessName = "获取用户动态路由")
    @Operation(
            summary = "获取当前登录用户的动态路由",
            description = "根据用户权限生成动态菜单树，用于前端左侧菜单栏渲染"
    )
    public ResponseResult<?> getUserRouters() {
        return ResponseResult.okResult(adminLoginService.getUserRouters());
    }

    @PostMapping("/logout")
    @Operation(
            summary = "用户注销",
            description = "退出登录并清除缓存的用户信息"
    )
    @SystemLog(businessName = "用户注销")
    public ResponseResult<?> logout() {
        return adminLoginService.logout();
    }
}
