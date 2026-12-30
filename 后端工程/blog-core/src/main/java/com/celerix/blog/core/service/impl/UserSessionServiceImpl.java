package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.service.UserSessionService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserSessionServiceImpl implements UserSessionService {

    private final RedisCache redisCache;

    @Override
    public void clearUserSessions(Long userId) {
        redisCache.afterCommit(() -> {
            redisCache.deleteObject(sessionKeys(userId));
            log.info("清理用户[{}]缓存成功", userId);
        });
    }

    @Override
    public void refreshUserSessions(User user) {
        redisCache.afterCommit(() -> {
            for (String key : sessionKeys(user.getId())) {
                LoginUser login = redisCache.getCacheObject(key);
                if (login == null) continue;
                long remaining = redisCache.getExpire(key);
                if (remaining > 0) {
                    login.setUser(user);
                    redisCache.redisTemplate.opsForValue().setIfPresent(key, login, remaining, TimeUnit.SECONDS);
                }
            }
        });
    }

    private List<String> sessionKeys(Long userId) {
        return List.of(SystemConstants.REDIS_ADMIN_LOGIN_KEY + userId, SystemConstants.REDIS_BLOG_LOGIN_KEY + userId);
    }
}
