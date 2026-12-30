package com.celerix.blog.admin.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.domain.vo.AdminUserLoginVo;
import com.celerix.blog.core.service.AdminLoginService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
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
            @Validated @RequestBody AdminUserLoginDto loginDto,
            HttpServletResponse response // 🌟 新增 response 参数用于写 Cookie
    ) {
        // 先调用 Service 执行真实登录逻辑
        AdminUserLoginVo loginVo = adminLoginService.login(loginDto);

        // 🌟 登录成功后，颁发 HttpOnly Cookie
        String token = loginVo.getToken();
        ResponseCookie cookie = ResponseCookie.from("Admin-Token", token)
                .httpOnly(true)      // 禁止 JS 读取
                .secure(true)       // HTTPS 环境建议改为 true
                .path("/")           // 全局生效
                .maxAge(7*24 * 60 * 60)// 24小时有效
                .sameSite("Lax")     // 防 CSRF
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        // 🌟 抹除返回体里的 Token
        loginVo.setToken("");

        return ResponseResult.okResult(loginVo);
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
    public ResponseResult<?> logout(HttpServletResponse response) { // 🌟 新增 response 参数用于清理 Cookie
        // 🌟 登出时清除 Cookie
        ResponseCookie cookie = ResponseCookie.from("Admin-Token", "")
                .httpOnly(true)
                .path("/")
                .maxAge(0) // 立即失效
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return adminLoginService.logout();
    }
}