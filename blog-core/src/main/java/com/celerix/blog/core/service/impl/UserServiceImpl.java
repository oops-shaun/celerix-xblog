package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.service.UserService;
import org.springframework.stereotype.Service;

/**
 * 用户表(User)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:37:03
 */
@Service("userService")
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

}
