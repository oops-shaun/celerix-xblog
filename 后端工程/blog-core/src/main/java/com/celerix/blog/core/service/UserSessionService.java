package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.entity.User;

/**
 * 用户会话管理服务 (专门处理 Token、踢人下线等逻辑)
 */
public interface UserSessionService {
    /**
     * 清理用户缓存（踢人下线）
     * @param userId 用户ID
     */
    void clearUserSessions(Long userId);

    void refreshUserSessions(User user);
}