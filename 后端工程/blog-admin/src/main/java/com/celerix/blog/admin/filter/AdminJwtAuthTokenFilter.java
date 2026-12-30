package com.celerix.blog.admin.filter;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.filter.JwtAuthTokenFilter;
import com.celerix.blog.core.mapper.MenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminJwtAuthTokenFilter extends JwtAuthTokenFilter {
    private final MenuMapper menuMapper;

    @Override
    protected LoginUser resolvePrincipal(LoginUser user) {
        Long id = user.getUser().getId();
        if (SystemConstants.ADMIN_ID.equals(id)) {
            return user;
        }
        // 避免 Redis 续期时保留已撤销的后台权限。
        return new LoginUser(user.getUser(), menuMapper.selectPermsByUserId(id));
    }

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
