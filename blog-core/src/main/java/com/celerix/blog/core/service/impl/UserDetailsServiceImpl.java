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

import java.util.List;
import java.util.Objects;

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
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }

        // 2. 检查用户状态 (建议放在这里做基础检查)
        if (SystemConstants.STATUS_DISABLE.equals(user.getStatus())) {
            throw new RuntimeException("账号已被停用");
        }

        // 3. 查询权限信息
        // 如果是后台管理员用户（type=1通常是前台，0是后台管理员，根据sys_user表设计调整）
        // sys_user 表注释：type 用户类型(0管理员, 1普通用户)
        List<String> permissions = null;
        if (Objects.equals(SystemConstants.USER_TYPE_ADMIN,user.getType())) {
            // 如果是超级管理员，通常拥有所有权限
            // 这里为了简单，我们定义一个特殊的权限标识 "admin" 或直接查询所有
            // 更好的做法是：写一个 selectAllPerms 方法查询所有可用权限
            // 这里演示：如果 ID 是 1 (超级管理员)，给所有权限
            if (Objects.equals(user.getId(), SystemConstants.ADMIN_ID)) {
                permissions = List.of("*:*:*"); // 这是一个通配符，表示拥有所有权限
            } else {
                // 其他管理员，查具体权限
                permissions = menuMapper.selectPermsByUserId(user.getId());
            }
        } else {
            // 普通用户（前台用户），可能不需要复杂权限，或者也走一样的查询
            permissions = menuMapper.selectPermsByUserId(user.getId());
        }
        // 4. 返回自定义的 LoginUser
        return new LoginUser(user, permissions);
    }
}
