package com.celerix.blog.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.celerix.blog.core.domain.entity.UserRole;

import java.util.List;
import java.util.Set;


/**
 * 用户和角色关联表(UserRole)表数据库访问层
 *
 * @author celerix
 * @since 2026-01-13 15:04:02
 */
public interface UserRoleMapper extends BaseMapper<UserRole> {

    List<Long> selectUsedRoleIds(Set<Long> roleIds);

    List<Long> selectRoleIdsByUserId(Long userId);

    List<Long> selectUserIdsByRoleId(Long roleId);
}
