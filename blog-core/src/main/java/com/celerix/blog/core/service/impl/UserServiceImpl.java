package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.utils.BeanCopyUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

/**
 * 用户表(User)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:37:03
 */
@Service("userService")
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserConverter userConverter;

    @Override
    public UserInfoVo userInfo() {
        // 1. 从 SecurityContext 获取当前 userId
        // 注意：因为有 JwtAuthTokenFilter，只要 Token 有效，这里就能取到值
        // 如果 Token 无效，SecurityConfig 会拦截，根本走不到这里
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // 这里的 getPrincipal() 取决于你在 LoginService 存入 Redis 的对象，以及 Filter 解析出的对象
        // 假设 Filter 解析出的 Principal 是 LoginUser
        // 简单起见，我们先用简单方式获取 ID，或者你可以封装一个 SecurityUtils
        Long userId = com.celerix.blog.core.utils.SecurityUtils.getUserId();

        // 2. 根据 ID 查询最新用户信息 (为了获取最新的昵称/头像)
        User user = getById(userId);

        // 3. 封装成 VO
        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(user);

        return userInfoVo;
    }
}
