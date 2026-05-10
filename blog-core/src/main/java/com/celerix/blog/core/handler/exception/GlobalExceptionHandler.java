package com.celerix.blog.core.handler.exception;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 处理自定义业务异常 (SystemException)
     */
    @ExceptionHandler(SystemException.class)
    public ResponseResult<?> systemExceptionHandler(SystemException e) {
        // 打印异常信息
        log.error("业务异常：{}", e.getMsg(), e);
        // 封装错误信息返回给前端，HTTP 状态码通常依然是 200，业务码是 e.getCode()
        return ResponseResult.errorResult(e.getCode(), e.getMsg());
    }

    /**
     * 处理 Spring Security 登录认证失败异常
     * 当 authenticationManager.authenticate() 失败时，会抛出 BadCredentialsException 或 InternalAuthenticationServiceException
     */
    @ExceptionHandler({BadCredentialsException.class, InternalAuthenticationServiceException.class})
    public ResponseResult<?> authenticationExceptionHandler(Exception e) {
        log.error("登录认证失败：{}", e.getMessage());
        // 返回统一的 "用户名或密码错误" 状态码 (505)
        return ResponseResult.errorResult(AppHttpCodeEnum.LOGIN_ERROR);
    }

    /**
     * 处理 @RequestBody 参数校验失败
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseResult<?> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        BindingResult bindingResult = e.getBindingResult();
        String msg = bindingResult.getFieldError() != null
                ? bindingResult.getFieldError().getDefaultMessage()
                : "参数校验失败";
        log.error("参数校验失败：{}", msg);
        return ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR, msg);
    }

    /**
     * 处理其他未知异常
     */
    @ExceptionHandler(Exception.class)
    public ResponseResult<?> exceptionHandler(Exception e) {
        log.error("出现系统未知异常！", e);
        // 绝对不能返回 e.getMessage()，统一返回模糊的业务提示
        return ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR.getCode(), "系统繁忙，请稍后再试");
    }

}