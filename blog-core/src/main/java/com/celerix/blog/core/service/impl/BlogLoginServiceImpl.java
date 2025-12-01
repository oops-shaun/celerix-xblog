package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.vo.BlogUserLoginVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.event.LoginEvent;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.BlogLoginService;
import com.celerix.blog.core.utils.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BlogLoginServiceImpl implements BlogLoginService {

    private static final Logger log = LoggerFactory.getLogger(BlogLoginServiceImpl.class);
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisCache redisCache; // 假设你封装了 RedisTemplate
    private final UserConverter userConverter;
    private final ApplicationEventPublisher eventPublisher;
    private final HttpServletRequest request;

    @Override
    public ResponseResult<?> login(BlogUserLoginDto blogUserLoginDto) {
        // 登录日志：提前获取环境信息 (在主线程获取，因为异步线程拿不到 Request)
        String ip = IpUtils.getIpAddr(request);
        String ua = request.getHeader("User-Agent");
        // ============================================

        String username = blogUserLoginDto.getUserName();
        // 1. 构建 Redis Key
        String failKey = SystemConstants.REDIS_LOGIN_FAIL_KEY + username;

        // 2. 【防暴力破解 - 前置检查】
        Integer failCount = redisCache.getCacheObject(failKey);
        if (failCount != null && failCount >= SystemConstants.MAX_RETRY_COUNT) {
            // 如果错误次数超过5次，直接抛出异常，禁止尝试
            // 使用 SYSTEM_ERROR 或者 自定义一个 CODE，这里为了演示直接用通用异常
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, "密码错误次数过多，请 5 分钟后再试");
        }

        Authentication authenticate = null;
        try {
            // 3. 执行认证
            UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(username, blogUserLoginDto.getPassword());

            // 如果密码错误，这里会抛出 BadCredentialsException
            authenticate = authenticationManager.authenticate(authenticationToken);

        } catch (Exception e) {
            // 4. 【防暴力破解 - 失败处理】
            // 捕获认证失败异常（密码错误、用户不存在等）
            if (e instanceof BadCredentialsException || e instanceof InternalAuthenticationServiceException) {
                // 计数器 +1
                if (failCount == null) {
                    // 第一次错误，设置初始值为1，过期时间5分钟
                    redisCache.setCacheObject(failKey, 1, SystemConstants.MAX_RETRY_TIME, TimeUnit.MINUTES);
                } else {
                    // 后续错误，次数+1，重新设置过期时间刷新窗口（或者保持原有过期时间也可，这里选择刷新窗口更严格）
                    redisCache.setCacheObject(failKey, failCount + 1, SystemConstants.MAX_RETRY_TIME, TimeUnit.MINUTES);
                }
            }
            // 继续抛出异常，让 GlobalExceptionHandler 处理报错信息给前端
            // 登录日志：【发布失败事件】
            String msg = (e instanceof BadCredentialsException) ? SystemConstants.LOG_LOGIN_FAIL : e.getMessage();
            eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_LOGIN_FAIL_FLAG, msg, ip, ua));

            throw e;
        }

        // 5. 【防暴力破解 - 成功清理】
        // 登录成功，清除失败记录
        if (failCount != null) {
            redisCache.deleteObject(failKey);
        }

        // 6. 获取认证后的 UserDetails (后续逻辑保持不变)
        if (Objects.isNull(authenticate)) {
            throw new SystemException(AppHttpCodeEnum.LOGIN_ERROR);
        }

        LoginUser loginUser = (LoginUser) authenticate.getPrincipal();
        String userId = loginUser.getUser().getId().toString();

        // 7. 生成 JWT
        String jwt = jwtUtils.createJwt(userId);

        // 8. 存入 Redis (登录状态)
        redisCache.setCacheObject(SystemConstants.REDIS_BLOG_LOGIN_KEY + userId, loginUser, 24, TimeUnit.HOURS);

        // 9. 封装响应
        UserInfoVo userInfoVo = userConverter.loginUsertoUserInfoVo(loginUser);
        BlogUserLoginVo vo = new BlogUserLoginVo(jwt, userInfoVo);

        // 登录日志：【发布成功事件】
        eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_LOGIN_SUCCESS_FLAG, SystemConstants.LOG_LOGIN_SUCCESS, ip, ua));
        return ResponseResult.okResult(vo);
    }

    @Override
    public ResponseResult<?> logout() {
        // 获取 Authentication，如果不为空才处理
        Authentication authentication = SecurityUtils.getAuthentication();
        if (authentication != null) {
            try {
                LoginUser loginUser = (LoginUser) authentication.getPrincipal();
                Long userId = loginUser.getUser().getId();
                redisCache.deleteObject(SystemConstants.REDIS_BLOG_LOGIN_KEY + userId);
            } catch (Exception e) {
                // 记录日志即可，无需抛异常给前端，前端只要看到 200 就行
                log.warn(SystemConstants.LOG_LOGOUT_FAIL);
            }
        }
        return ResponseResult.okResult();
    }
}
