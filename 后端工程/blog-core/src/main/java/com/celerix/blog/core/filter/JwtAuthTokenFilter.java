package com.celerix.blog.core.filter;

import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.utils.JwtUtils;
import com.celerix.blog.core.utils.RedisCache;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public abstract class JwtAuthTokenFilter extends OncePerRequestFilter {

    @Autowired
    protected JwtUtils jwtUtils;

    @Autowired
    protected RedisCache redisCache;

    @Autowired
    protected UserMapper userMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {

        String token = request.getHeader("token");

        // 兼容 Bearer 模式
        if (!StringUtils.hasText(token)) {
            String bearerToken = request.getHeader("Authorization");
            if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
                token = bearerToken.substring(7);
            }
        }

        // ================== 🛡️ 安全审计新增：从 Cookie 获取 Token ==================
        if (!StringUtils.hasText(token) && request.getCookies() != null) {
            String targetCookieName = getTokenCookieName(); // 🌟 动态获取当前模块需要的 Cookie 名字
            for (Cookie cookie : request.getCookies()) {
                if (targetCookieName.equals(cookie.getName())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }

        // 如果依然没有 Token，直接放行让后面的 Spring Security 去拦截报错
        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId;
        try {
            Claims claims = jwtUtils.parseJwt(token);
            userId = claims.getSubject();
        } catch (Exception e) {
            // Token 无效 (或超出了7天的极限寿命)，放行让安全框架拦截
            filterChain.doFilter(request, response);
            return;
        }

        String redisKey = getRedisKey(userId);
        LoginUser loginUser = redisCache.getCacheObject(redisKey);

        if (Objects.isNull(loginUser)) {
            // Redis 中会话已过期（比如超过 24 小时没操作），放行触发 401
            filterChain.doFilter(request, response);
            return;
        }

        // ================== 🌟 无感滑动续期核心逻辑 ==================
        // 用户处于活跃状态，重置 Redis 中的会话过期时间为 24 小时
        // 这样只要用户每天都有操作，登录态就永远不会过期
        redisCache.setCacheObject(redisKey, loginUser, 24, TimeUnit.HOURS);
        // ==============================================================

        // ================== 🌟 优雅更新最后登录时间（防抖/节流设计） ==================
        Date lastLoginDate = loginUser.getUser().getLoginDate();
        long now = System.currentTimeMillis();
        // 阈值：12 小时 (12 * 60 * 60 * 1000 = 43200000 ms)
        // 如果是第一次登录(null) 或者 距离上次刷新已经超过 12 小时
        if (lastLoginDate == null || now - lastLoginDate.getTime() > 43200000L) {
            Date newLoginDate = new Date();
            // 1. 异步或快速更新数据库 (仅更新 login_date 字段以保证极速)
            User updateTimeUser = new User();
            updateTimeUser.setId(Long.valueOf(userId));
            updateTimeUser.setLoginDate(newLoginDate);
            userMapper.updateById(updateTimeUser);

            // 2. 同步更新 Redis 中的对象，防止短时间内重复触发
            loginUser.getUser().setLoginDate(newLoginDate);
            redisCache.setCacheObject(redisKey, loginUser, 24, TimeUnit.HOURS);
        }


        loginUser = resolvePrincipal(loginUser);
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);

        filterChain.doFilter(request, response);
    }

    protected LoginUser resolvePrincipal(LoginUser user) {
        return user;
    }

    // 🌟 抽象方法：获取 Cookie 的名字
    protected abstract String getTokenCookieName();

    protected abstract String getRedisKey(String userId);
}