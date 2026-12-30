package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.ChangeRoleStatusDto;
import com.celerix.blog.core.domain.dto.RoleDto;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.RoleVo;

import java.util.Set;


/**
 * 角色表(Role)表服务接口
 *
 * @author celerix
 * @since 2026-01-11 21:48:19
 */
public interface RoleService extends IService<Role> {
    Set<String> selectRoleKeyByUserId(Long id);

    PageVo<?> list(Integer pageNum, Integer pageSize, String name, String status);

    RoleVo roleDetail(Integer roleId);

    boolean addRole(RoleDto roleDto);

    boolean updateRole(RoleDto roleDto);

    boolean deleteRole(Set<Long> roleIds);

    boolean changeRoleStatus(ChangeRoleStatusDto changeRoleStatusDto);
}

