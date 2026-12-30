package com.celerix.blog.admin.filter;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.filter.JwtAuthTokenFilter;
import org.springframework.stereotype.Component;

@Component
public class AdminJwtAuthTokenFilter extends JwtAuthTokenFilter {
    @Override
    protected String getRedisKey(String userId) {
        return SystemConstants.REDIS_ADMIN_LOGIN_KEY + userId;
    }
    // 🌟 新增：告诉父类，后台只提取 Admin-Token
    @Override
    protected String getTokenCookieName() {
        return "Admin-Token";
    }
}
