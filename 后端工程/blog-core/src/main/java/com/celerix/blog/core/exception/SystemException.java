package com.celerix.blog.core.exception;

import com.celerix.blog.core.enums.AppHttpCodeEnum;
import lombok.Getter;

/**
 * 自定义业务异常
 * 用于在业务逻辑中抛出特定的错误码
 */
@Getter
public class SystemException extends RuntimeException {

    private int code;

    private String msg;

    public SystemException(AppHttpCodeEnum httpCodeEnum) {
        super(httpCodeEnum.getMsg());
        this.code = httpCodeEnum.getCode();
        this.msg = httpCodeEnum.getMsg();
    }

    // 也支持自定义错误信息
    public SystemException(AppHttpCodeEnum httpCodeEnum, String msg) {
        super(msg);
        this.code = httpCodeEnum.getCode();
        this.msg = msg;
    }
}