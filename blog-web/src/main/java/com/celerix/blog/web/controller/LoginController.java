package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;
import com.celerix.blog.core.service.BlogLoginService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LoginController {

    private final BlogLoginService blogLoginService;

    @PostMapping("/login")
    @SystemLog(businessName = "前台-用户登录")
    public ResponseResult<?> login(@RequestBody @Validated BlogUserLoginDto loginDto) {
        return blogLoginService.login(loginDto);
    }

    // 2. 新增退出登录接口
    @PostMapping("/logout")
    @SystemLog(businessName = "前台-用户注销")
    public ResponseResult<?> logout() {
        return blogLoginService.logout();
    }

}
