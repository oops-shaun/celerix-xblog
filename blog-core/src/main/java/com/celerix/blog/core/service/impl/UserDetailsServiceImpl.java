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
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors; // 🌟 新增导入 Collectors

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final MenuMapper menuMapper;
    private static final Logger logger = LoggerFactory.getLogger(UserDetailsServiceImpl.class);
    // 要想使用mapper必须在SpringBoot的启动类中使用@MapperScan注解来使mapper注入
    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // 1. 查询数据库
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUserName, username);
        User user = userMapper.selectOne(queryWrapper);

        if (Objects.isNull(user)) {
            // 这里抛出的异常会被 AuthenticationManager 捕获并转化为 BadCredentialsException
            throw new UsernameNotFoundException("用户不存在");
        }

        // 2. 检查用户状态
        // 如果用户被禁用，直接抛出 DisabledException，阻止生成 Token
        if (SystemConstants.STATUS_DISABLE.equals(user.getStatus())) {
            // 抛 Security 标准异常，
            throw new DisabledException("该账号已被停用");
        }

        // 3. 查询权限信息
        // 核心逻辑：这里不需要判断角色是否禁用。
        // 因为我们在 selectPermsByUserId 的 SQL 里已经加了 r.status = '0'
        // 如果角色被禁用，这里查出来的 permissions 就是空的，用户登录后看啥都是 403，符合预期。
        Set<String> permissions;

        // 判断是否是后台用户 (根据你的业务，假设 type 1 是前台，0 是后台，或者用常量判断)
        if (SystemConstants.USER_TYPE_ADMIN.equals(user.getType())) {
            // 如果是超级管理员 (ID=1)
            if (SystemConstants.ADMIN_ID.equals(user.getId())) {
                permissions = Set.of("*:*:*");
            } else {
                // 🌟 核心修改点：过滤掉数据库里查出来的空字符串和 null
                Set<String> perms = menuMapper.selectPermsByUserId(user.getId());
                permissions = perms.stream()
                        .filter(p -> p != null && !p.trim().isEmpty())
                        .collect(Collectors.toSet());
            }
        } else {
            // 前台用户通常没有后台菜单权限
            permissions = new HashSet<>();
        }

        // 4. 返回 LoginUser
        // LoginUser 构造函数里 user, permissions
        return new LoginUser(user, permissions);
    }
}