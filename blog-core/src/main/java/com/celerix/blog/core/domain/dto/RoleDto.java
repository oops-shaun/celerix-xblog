package com.celerix.blog.core.domain.dto;

import com.baomidou.mybatisplus.annotation.TableName;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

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
public class RoleDto {
    // 角色ID
    private Long id;

    // 角色名称
    private String roleName;

    // 权限字符(如: admin, common)
    private String roleKey;

    // 显示顺序
    private Integer roleSort;

    // 状态(0正常, 1停用)
    private String status;

    private Date createTime;

    private String remark;

    // 【新增】菜单ID列表，用于接收前端传来的权限选择
    private List<Long> menuIds;
}
