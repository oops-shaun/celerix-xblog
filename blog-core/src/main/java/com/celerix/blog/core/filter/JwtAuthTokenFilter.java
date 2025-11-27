package com.celerix.blog.core.filter;

import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.utils.JwtUtils;
import com.celerix.blog.core.utils.RedisCache;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

// 注意：去掉 @Component，因为它变成了抽象类，不能直接实例化
// @Component
public abstract class JwtAuthTokenFilter extends OncePerRequestFilter {

    @Autowired
    protected JwtUtils jwtUtils;

    @Autowired
    protected RedisCache redisCache;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = request.getHeader("token");
        if (!StringUtils.hasText(token)) {
            // 兼容 Bearer 模式
            String bearerToken = request.getHeader("Authorization");
            if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
                token = bearerToken.substring(7);
            }
        }

        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        String userId;
        try {
            Claims claims = jwtUtils.parseJwt(token);
            userId = claims.getSubject();
        } catch (Exception e) {
            // Token 无效，放行让 Security 处理
            filterChain.doFilter(request, response);
            return;
        }

        // 【核心差异点】调用抽象方法获取 Redis Key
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

    /**
     * 抽象方法：由子类决定去哪个 Redis Key 查用户信息
     */
    protected abstract String getRedisKey(String userId);
}