package com.celerix.blog.core.interceptor;

import com.celerix.blog.core.service.SiteStatsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class VisitInterceptor implements HandlerInterceptor {

    private final SiteStatsService siteStatsService;

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) throws Exception {
        // 记录一次全站访问
        siteStatsService.recordVisit();
        return true;
    }
}