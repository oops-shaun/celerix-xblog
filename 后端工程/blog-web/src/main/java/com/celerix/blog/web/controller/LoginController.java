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
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class LoginController {

    private final BlogLoginService blogLoginService;

    @PostMapping("/login")
    @SystemLog(businessName = "前台-用户登录")
    public ResponseResult<?> login(@RequestBody @Validated BlogUserLoginDto loginDto, HttpServletResponse response) {
        ResponseResult<?> result = blogLoginService.login(loginDto);

        if (result.getCode() == 200) {
            setLoginCookie(response, (BlogUserLoginVo) result.getData());
        }

        return result;
    }

    @PostMapping("/register")
    @SystemLog(businessName = "前台-用户注册")
    public ResponseResult<?> register(@RequestBody @Validated BlogUserLoginDto dto, HttpServletResponse response) {
        ResponseResult<?> result = blogLoginService.register(dto);
        if (result.getCode() == 200) {
            setLoginCookie(response, (BlogUserLoginVo) result.getData());
        }
        return result;
    }

    @PostMapping("/logout")
    @SystemLog(businessName = "前台-用户注销")
    public ResponseResult<?> logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("Blog-Token", "")
                .httpOnly(true)
                .path("/")
                .maxAge(0)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return blogLoginService.logout();
    }

    private void setLoginCookie(HttpServletResponse response, BlogUserLoginVo vo) {
        String token = vo.getToken();
        ResponseCookie cookie = ResponseCookie.from("Blog-Token", token)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .maxAge(7 * 24 * 60 * 60)
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        vo.setToken("");
    }
}
