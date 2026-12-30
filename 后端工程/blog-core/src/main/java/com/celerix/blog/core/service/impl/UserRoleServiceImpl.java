package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.entity.UserRole;
import com.celerix.blog.core.mapper.UserRoleMapper;
import com.celerix.blog.core.service.UserRoleService;
import org.springframework.stereotype.Service;

/**
 * 用户和角色关联表(UserRole)表服务实现类
 *
 * @author celerix
 * @since 2026-01-13 17:03:21
 */
@Service("userRoleService")
public class UserRoleServiceImpl extends ServiceImpl<UserRoleMapper, UserRole> implements UserRoleService {

}
