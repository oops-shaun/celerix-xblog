package com.celerix.blog.core.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.dto.UpdateUserInfoDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.utils.BeanCopyUtils;
import com.celerix.blog.core.utils.RedisCache;
import com.celerix.blog.core.utils.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 用户表(User)表服务实现类
 *
 * @author celerix
 * @since 2025-11-21 22:37:03
 */
@Service("userService")
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    private final UserConverter userConverter;
    private final RedisCache redisCache;

    @Override
    public UserInfoVo userInfo() {
        // 1. 从 SecurityContext 获取当前 userId
        // 注意：因为有 JwtAuthTokenFilter，只要 Token 有效，这里就能取到值
        // 如果 Token 无效，SecurityConfig 会拦截，根本走不到这里
        Authentication authentication = SecurityUtils.getAuthentication();
        // 这里的 getPrincipal() 取决于你在 LoginService 存入 Redis 的对象，以及 Filter 解析出的对象
        // 假设 Filter 解析出的 Principal 是 LoginUser
        Long userId = SecurityUtils.getUserId();

        // 2. 根据 ID 查询最新用户信息 (为了获取最新的昵称/头像)
        User user = getById(userId);

        // 3. 封装成 VO
        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(user);

        return userInfoVo;
    }

    @Override
    @Transactional
    public boolean updateUserInfoDto(UpdateUserInfoDto updateUserInfoDto) {
        // 修改数据库
        Long userId = SecurityUtils.getUserId();
        LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, userId)
                        .set(User::getNickName,updateUserInfoDto.getNickName())
                        .set(User::getAvatar,updateUserInfoDto.getAvatar())
                        .set(User::getSex,updateUserInfoDto.getSex())
                        .set(User::getEmail,updateUserInfoDto.getEmail());
        boolean update_opr = update(updateWrapper);
        if (update_opr){
            // 更新Redis
            String redisKey = SystemConstants.REDIS_BLOG_LOGIN_KEY + userId;
            LoginUser loginUser = redisCache.getCacheObject(redisKey);
            if (loginUser != null) {
                // 更新 LoginUser 中的 User 信息
                // 注意：这里不能直接用 userDto 覆盖，因为 userDto 字段不全
                // 我们可以只更新变动的字段，或者重新查一遍 DB (为了稳妥，查 DB 最准)
                User updatedUser = getById(userId);
                loginUser.setUser(updatedUser);

                // 4.3 写回 Redis (保持原有的过期时间)
                // 获取剩余过期时间
                long expire = redisCache.getExpire(redisKey);
                if (expire > 0) {
                    redisCache.setCacheObject(redisKey, loginUser, (int) expire, TimeUnit.SECONDS);
                } else {
                    // 如果恰好过期了或者没取到，给个默认值，比如 24 小时
                    redisCache.setCacheObject(redisKey, loginUser, 24, TimeUnit.HOURS);
                }
                log.info("用户ID：{} 更新用户信息成功！", userId);
                return true;
            }
        }else {
            log.error("用户ID：{} 更新用户信息失败！", userId);
        }
        return false;
    }
}
