package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.entity.Role;

import java.util.List;
import java.util.Set;


/**
 * 角色表(Role)表服务接口
 *
 * @author celerix
 * @since 2026-01-11 21:48:19
 */
public interface RoleService extends IService<Role> {
    Set<String> selectRoleKeyByUserId(Long id);
}

