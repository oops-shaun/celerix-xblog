package com.celerix.blog.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.celerix.blog.core.domain.entity.RoleMenu;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;


/**
 * 角色和菜单关联表(RoleMenu)表数据库访问层
 *
 * @author celerix
 * @since 2026-01-13 14:52:42
 */
public interface RoleMenuMapper extends BaseMapper<RoleMenu> {

    int deleteByRoleIds(@Param("roleIds") Set<Long> roleIds);

    List<Long> selectMenuIdsByRoleId(Long roleId);
}
