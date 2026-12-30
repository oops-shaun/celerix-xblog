package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.ChangeRoleStatusDto;
import com.celerix.blog.core.domain.dto.RoleDto;
import com.celerix.blog.core.domain.entity.Role;
import com.celerix.blog.core.domain.vo.RoleSimpleVo;
import com.celerix.blog.core.domain.vo.RoleVo;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface RoleConverter {

    Role toRole(RoleDto roleDto);

    RoleVo toRoleVo(Role role);

    Role toRole(ChangeRoleStatusDto changeRoleStatusDto);

    List<RoleSimpleVo> toRoleSimpleVos(List<Role> roles);
}
