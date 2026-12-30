package com.celerix.blog.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.vo.RoleSimpleVo;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;


/**
 * 角色表(Role)表数据库访问层
 *
 * @author celerix
 * @since 2026-01-11 21:48:19
 */
public interface RoleMapper extends BaseMapper<Role> {

    Set<String> selectRoleKeyByUserId(Long id);

    int batchLogicalDelete(@Param("roleIds") Set<Long> roleIds);

    List<RoleSimpleVo> selectAllRoles();
}
