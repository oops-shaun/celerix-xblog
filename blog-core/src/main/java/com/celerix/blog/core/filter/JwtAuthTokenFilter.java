package com.celerix.blog.core.filter;

import com.celerix.blog.core.domain.entity.LoginUser;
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
import java.util.Objects;

public abstract class JwtAuthTokenFilter extends OncePerRequestFilter {

    @Autowired
    protected JwtUtils jwtUtils;

    @Autowired
    protected RedisCache redisCache;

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
            // Token 无效，放行
            filterChain.doFilter(request, response);
            return;
        }

        String redisKey = getRedisKey(userId);
        LoginUser loginUser = redisCache.getCacheObject(redisKey);

        if (Objects.isNull(loginUser)) {
            filterChain.doFilter(request, response);
            return;
        }

        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);

        filterChain.doFilter(request, response);
    }

    // 🌟 新增的抽象方法：获取 Cookie 的名字
    protected abstract String getTokenCookieName();

    protected abstract String getRedisKey(String userId);
}