package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 系统登录记录(LoginLog)表实体类
 *
 * @author celerix
 * @since 2025-12-01 13:56:07
 */
@SuppressWarnings("serial")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_login_log")
@Schema(name = "登录日志实体表")
public class LoginLog  {
// 访问ID
    @TableId
    private Long id;

// 用户账号
    private String userName;
// 登录IP地址
    private String ipaddr;
// 登录地点
    private String loginLocation;
// 浏览器类型
    private String browser;
// 操作系统
    private String os;
// 邮箱
    private String email;
// 登录状态（0成功 1失败）
    private String status;
// 提示消息
    private String msg;
// 访问时间
    private Date loginTime;
// 逻辑删除
    private Integer delFlag;



}
