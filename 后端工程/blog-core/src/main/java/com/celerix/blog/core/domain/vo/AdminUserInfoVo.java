package com.celerix.blog.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserInfoVo {
    // 1. 基础用户信息
    private UserInfoVo user;

    // 2. 权限标识集合 (核心鉴权数据)
    // 对应 sys_menu 表的 perms 字段，如 ["system:user:add", "blog:article:list"]
    private Set<String> permissions;

    // 3. 角色标识集合
    // 对应 sys_role 表的 role_key 字段，如 ["admin", "common"]
    // 角色通常也建议用 Set，防止重复角色
    private Set<String> roles;
}
