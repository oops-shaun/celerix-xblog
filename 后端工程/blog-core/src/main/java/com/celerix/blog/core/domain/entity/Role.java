package com.celerix.blog.core.domain.entity;

import java.util.Date;

import java.io.Serializable;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
/**
 * 角色表(Role)表实体类
 *
 * @author celerix
 * @since 2026-01-11 21:48:19
 */
@SuppressWarnings("serial")
@Data
@AllArgsConstructor
@NoArgsConstructor
@TableName("sys_role")
@Schema(name = "角色实体表")
public class Role  {
// 角色ID@TableId
    private Long id;

// 角色名称
    private String roleName;
// 权限字符(如: admin, common)
    private String roleKey;
// 显示顺序
    private Integer roleSort;
// 状态(0正常, 1停用)
    private String status;

    private Long createBy;

    private Date createTime;

    private Long updateBy;

    private Date updateTime;

    private Integer delFlag;

    private String remark;



}
