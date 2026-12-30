package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.service.UserSessionService;
import com.celerix.blog.core.utils.RedisCache;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserSessionServiceImpl implements UserSessionService {

    private final RedisCache redisCache;

    @Override
    public void clearUserSessions(Long userId) {
        List<String> keysToDelete = Arrays.asList(
                SystemConstants.REDIS_ADMIN_LOGIN_KEY + userId,
                SystemConstants.REDIS_BLOG_LOGIN_KEY + userId
        );

        // 如果当前存在事务，则注册回调，确保事务提交后再删 Redis
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    redisCache.deleteObject(keysToDelete);
                    log.info("事务提交后，清理用户[{}]缓存成功", userId);
                }
            });
        } else {
            // 没有事务则直接删
            redisCache.deleteObject(keysToDelete);
            log.info("清理用户[{}]缓存成功", userId);
        }
    }
}
