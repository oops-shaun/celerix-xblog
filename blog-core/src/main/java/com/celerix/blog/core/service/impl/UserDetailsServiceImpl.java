package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.mapper.MenuMapper;
import com.celerix.blog.core.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final MenuMapper menuMapper;
    private static final Logger logger = LoggerFactory.getLogger(UserDetailsServiceImpl.class);
    // 要想使用mapper必须在SpringBoot的启动类中使用@MapperScan注解来使mapper注入
    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 查询数据库
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUserName, username);
        User user = userMapper.selectOne(queryWrapper);
        if (Objects.isNull(user)) {
            throw new UsernameNotFoundException("用户不存在");
        }

        // 2. 检查用户状态 (建议放在这里做基础检查)
        if (SystemConstants.STATUS_DISABLE.equals(user.getStatus())) {
            throw new RuntimeException("账号已被停用");
        }

        // 3. 查询权限信息
        // 如果是后台管理员用户（type=1通常是前台，0是后台管理员，根据sys_user表设计调整）
        // sys_user 表注释：type 用户类型(0管理员, 1普通用户)
        Set<String> permissions = null;
        if (Objects.equals(SystemConstants.USER_TYPE_ADMIN, user.getType())) {
            if (Objects.equals(user.getId(), SystemConstants.ADMIN_ID)) {
                // 超管给予所有权限
                permissions = Set.of("*:*:*");
            } else {
                // 其它用户查询所拥有的权限
                permissions = menuMapper.selectPermsByUserId(user.getId());
            }
        } else {
            // 普通用户逻辑...
            permissions = new HashSet<>();
        }
        // 4. 返回自定义的 LoginUser
        return new LoginUser(user, permissions);
    }
}
