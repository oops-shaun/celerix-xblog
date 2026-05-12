package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;
import com.celerix.blog.core.domain.vo.BlogUserLoginVo;
import com.celerix.blog.core.service.BlogLoginService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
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
    public ResponseResult<?> login(@RequestBody @Validated BlogUserLoginDto loginDto, HttpServletResponse response) {
        ResponseResult<?> result = blogLoginService.login(loginDto);

        // 登录成功，颁发 HttpOnly Cookie
        if (result.getCode() == 200) {
            BlogUserLoginVo vo = (BlogUserLoginVo) result.getData();
            String token = vo.getToken();

            // 构建安全的 Cookie
            ResponseCookie cookie = ResponseCookie.from("Blog-Token", token)
                    .httpOnly(true)      // 🛡️ 核心防线：禁止 JS 读取，彻底防御 XSS
                    .secure(true)       // 如果你网站部署了 HTTPS，强烈建议改为 true
                    .path("/")           // 全局生效
                    .maxAge(7*24 * 60 * 60)// 过期时间 (24小时)，与 Redis 保持一致
                    .sameSite("Lax")     // 🛡️ 核心防线：防止 CSRF 跨站请求伪造
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

            // 🛡️ 抹除 Response Body 中的 Token，切断前端将 Token 存入 localStorage 的幻想
            vo.setToken("");
        }

        return result;
    }

    @PostMapping("/logout")
    @SystemLog(businessName = "前台-用户注销")
    public ResponseResult<?> logout(HttpServletResponse response) {
        // 退出登录，清空 Cookie
        ResponseCookie cookie = ResponseCookie.from("Blog-Token", "")
                .httpOnly(true)
                .path("/")
                .maxAge(0) // 设置为 0 立即删除
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return blogLoginService.logout();
    }
}