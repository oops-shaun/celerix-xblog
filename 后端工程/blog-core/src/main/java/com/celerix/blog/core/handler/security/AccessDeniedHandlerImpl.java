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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 权限不足处理器 (403)
 */
@Component
@Slf4j
public class AccessDeniedHandlerImpl implements AccessDeniedHandler {

    @Resource
    private ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {

        log.warn("用户无权访问资源：{}，原因：{}", request.getRequestURI(), accessDeniedException.getMessage());

        ResponseResult<?> result = ResponseResult.errorResult(AppHttpCodeEnum.NO_OPERATOR_AUTH.getCode(), "您的权限不足");

        WebUtils.renderString(response, objectMapper.writeValueAsString(result));
    }
}