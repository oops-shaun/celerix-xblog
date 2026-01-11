package com.celerix.blog.admin.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.service.AdminLoginService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminLoginController {

    private final AdminLoginService adminLoginService;

    @PostMapping("/login")
    @SystemLog(businessName = "后台-用户登录")
    public ResponseResult<?> login(@RequestBody @Validated AdminUserLoginDto loginDto) {
        return adminLoginService.login(loginDto);
    }

    @GetMapping("/userInfo")
    @SystemLog(businessName = "后台-获取用户权限")
    public ResponseResult<?> gerUserInfo() {
        return ResponseResult.okResult(adminLoginService.gerUserInfo());
    }

    @GetMapping("/userRouters")
    @SystemLog(businessName = "后台-获取用户路由")
    public ResponseResult<?> gerUserRouters() {
        return ResponseResult.okResult(adminLoginService.gerUserRouters());
    }


    @PostMapping("/logout")
    @SystemLog(businessName = "后台-用户注销")
    public ResponseResult<?> logout() {
        return adminLoginService.logout();
    }
}
