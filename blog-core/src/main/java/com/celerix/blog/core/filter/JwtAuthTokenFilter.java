package com.celerix.blog.core.filter;

import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.utils.JwtUtils;
import com.celerix.blog.core.utils.RedisCache;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor; // 确保 pom.xml 里有 Lombok
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
// 这一行非常重要，它会自动生成包含 redisCache 和 jwtUtils 的构造方法，实现自动注入
@RequiredArgsConstructor
public class JwtAuthTokenFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final RedisCache redisCache;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        // 1. 获取 token
        String token = request.getHeader("token");
        // 如果 header 中没有 token，尝试从 Authorization 中获取 (兼容 Bearer 模式)
        if (!StringUtils.hasText(token)) {
            String bearerToken = request.getHeader("Authorization");
            if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
                token = bearerToken.substring(7);
            }
        }

        // 如果最终没有获取到 token，直接放行 (让 Spring Security 后面的过滤器去拦截未登录请求)
        if (!StringUtils.hasText(token)) {
            filterChain.doFilter(request, response);
            return;
        }

        // 2. 解析 token 获取 userId
        String userId;
        try {
            Claims claims = jwtUtils.parseJwt(token);
            userId = claims.getSubject(); // 获取载荷中的 Subject (我们存的是 UserId)
        } catch (Exception e) {
            // Token 非法、过期或被篡改
            // 响应 401 给前端，或者直接放行让 Security 处理
            // 这里为了简单，打印日志并直接响应错误
            response.setStatus(401);
            response.setContentType("application/json");
            response.setCharacterEncoding("utf-8");
            response.getWriter().print("{\"code\":401,\"msg\":\"Token非法或已过期\"}");
            return;
        }

        // 3. 从 Redis 获取用户信息
        String redisKey = "blog_login:" + userId;
        // 这里的 LoginUser 是我们之前定义的 com.celerix.blog.core.domain.entity.LoginUser
        LoginUser loginUser = redisCache.getCacheObject(redisKey);

        // 如果 Redis 里查不到，说明登录早已过期，或者被强制下线了
        if (Objects.isNull(loginUser)) {
            response.setStatus(401);
            response.setContentType("application/json");
            response.setCharacterEncoding("utf-8");
            response.getWriter().print("{\"code\":401,\"msg\":\"用户登录状态已过期，请重新登录\"}");
            return;
        }

        // 4. 存入 SecurityContextHolder
        //以此告诉 Spring Security：当前用户已认证通过，你是谁 (loginUser)，你有什么权限 (getAuthorities)
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(loginUser, null, loginUser.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(authenticationToken);

        // 5. 放行
        filterChain.doFilter(request, response);
    }
}