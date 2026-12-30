package com.celerix.blog.core.handler.security;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.utils.WebUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 认证失败处理器 (401)
 */
@Component
@Slf4j
public class AuthenticationEntryPointImpl implements AuthenticationEntryPoint {

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        // 打印异常信息，方便调试
        log.warn("匿名用户尝试访问受保护资源：{}，原因：{}", request.getRequestURI(), authException.getMessage());

        // 响应 JSON
        ResponseResult<?> result = ResponseResult.errorResult(AppHttpCodeEnum.NEED_LOGIN.getCode(), "用户认证失败，请重新登录");

        // 使用 WebUtils 渲染字符串到客户端
        WebUtils.renderString(response, objectMapper.writeValueAsString(result));
    }
}