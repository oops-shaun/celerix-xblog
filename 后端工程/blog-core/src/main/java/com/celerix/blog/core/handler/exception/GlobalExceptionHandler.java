package com.celerix.blog.core.handler.exception;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.sql.SQLException;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 处理自定义业务异常 (SystemException)
     */
    @ExceptionHandler(SystemException.class)
    public ResponseResult<?> systemExceptionHandler(SystemException e) {
        log.error("业务异常：{}", e.getMsg(), e);
        return ResponseResult.errorResult(e.getCode(), e.getMsg());
    }

    /**
     * 处理 Spring Security 登录认证失败异常
     */
    @ExceptionHandler({BadCredentialsException.class, InternalAuthenticationServiceException.class})
    public ResponseResult<?> authenticationExceptionHandler(Exception e) {
        log.error("登录认证失败：{}", e.getMessage());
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

    // ================== 🛡️ 安全审计增强部分 ==================

    /**
     * 拦截底层数据库异常 (防止 SQL 注入报错和表结构泄露)
     */
    @ExceptionHandler({SQLException.class, DataAccessException.class})
    public ResponseResult<?> handleDatabaseException(Exception e) {
        // 日志打印完整的堆栈供开发排查
        log.error("数据库底层异常，可能存在脏数据或恶意注入：", e);
        // 返回给前端的绝对是安全的模糊提示
        return ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR.getCode(), "系统数据繁忙，请联系管理员");
    }

    /**
     * 终极兜底：拦截其他所有未知异常和 Error
     */
    @ExceptionHandler(Throwable.class)
    public ResponseResult<?> exceptionHandler(Throwable e) {
        log.error("出现系统未知严重异常！", e);
        // 绝对不能返回 e.getMessage()
        return ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR.getCode(), "系统繁忙，请稍后再试");
    }
}