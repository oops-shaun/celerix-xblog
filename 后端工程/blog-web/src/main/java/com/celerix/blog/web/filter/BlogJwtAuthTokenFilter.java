package com.celerix.blog.web.filter;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.filter.JwtAuthTokenFilter;
import org.springframework.stereotype.Component;

@Component
public class BlogJwtAuthTokenFilter extends JwtAuthTokenFilter {

    @Override
    protected String getRedisKey(String userId) {
        // 前台使用 blog_login: 前缀
        // 注意：这里需要确保你之前的 BlogLoginServiceImpl 存的时候也是用的这个 Key
        // 我们之前改为了统一的 REDIS_LOGIN_USER_KEY，你可以再改回去区分前后台
        return SystemConstants.REDIS_BLOG_LOGIN_KEY + userId;
    }
    // 🌟 新增：告诉父类，前台只提取 Blog-Token
    @Override
    protected String getTokenCookieName() {
        return "Blog-Token";
    }
}