package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.convert.ArticleConverter;
import com.celerix.blog.core.convert.UserConverter;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.BlogUserLoginVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.event.LoginEvent;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.mapper.UserMapper;
import com.celerix.blog.core.service.SiteConfigService;
import com.celerix.blog.core.service.BlogLoginService;
import com.celerix.blog.core.utils.*;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BlogLoginServiceImpl implements BlogLoginService {

    private static final Logger log = LoggerFactory.getLogger(BlogLoginServiceImpl.class);
    private final AuthenticationManager authenticationManager;
    private final SiteConfigService siteConfigService;
    private final JwtUtils jwtUtils;
    private final RedisCache redisCache;
    private final UserConverter userConverter;
    private final ApplicationEventPublisher eventPublisher;
    private final HttpServletRequest request;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public ResponseResult<?> login(BlogUserLoginDto blogUserLoginDto) {
        // 登录日志：提前获取环境信息 (在主线程获取，因为异步线程拿不到 Request)
        String ip = IpUtils.getIpAddr(request);
        String ua = request.getHeader("User-Agent");
        // ============================================

        String username = blogUserLoginDto.getUserName();
        // 1. 构建 Redis Key
        String failKey = SystemConstants.REDIS_LOGIN_FAIL_KEY + username;

        // 2. 防暴力破解 - 前置检查
        Integer failCount = redisCache.getCacheObject(failKey);
        if (failCount != null && failCount >= SystemConstants.MAX_RETRY_COUNT) {
            String msg = String.format("密码错误次数过多，请 %d 分钟后再试", SystemConstants.MAX_RETRY_TIME);
            // 发布失败事件
            eventPublisher.publishEvent(new LoginEvent(username, "1", msg, ip, ua));
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR, msg);
        }

        Authentication authenticate = null;
        try {
            // 3. 执行认证
            UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(username, blogUserLoginDto.getPassWord());

            // 如果密码错误，这里会抛出 BadCredentialsException
            authenticate = authenticationManager.authenticate(authenticationToken);

        } catch (Exception e) {
            // 5. 【防暴力破解 - 失败处理】
            if (e instanceof BadCredentialsException || e instanceof InternalAuthenticationServiceException) {
                // 计算当前错误次数
                int currentCount = (failCount == null ? 0 : failCount) + 1;

                // 存入 Redis (刷新过期时间)
                redisCache.setCacheObject(failKey, currentCount, SystemConstants.MAX_RETRY_TIME, TimeUnit.MINUTES);

                // 计算剩余次数
                int remaining = SystemConstants.MAX_RETRY_COUNT - currentCount;

                // 生成提示消息
                String errorMsg;
                if (remaining > 0) {
                    errorMsg = String.format("用户名或密码错误，您还可以尝试 %d 次", remaining);
                } else {
                    errorMsg = String.format("密码错误次数过多，请 %d 分钟后再试", SystemConstants.MAX_RETRY_TIME);
                }
                // 发布登录失败事件
                eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.STATUS_DISABLE, errorMsg, ip, ua));

                // 重点：抛出自定义异常，而不是原始的 BadCredentialsException
                // 这样 GlobalExceptionHandler 会捕获 SystemException 并直接返回我们的 errorMsg 给前端
                throw new SystemException(AppHttpCodeEnum.LOGIN_ERROR, errorMsg);
            }
            // 继续抛出异常，让 GlobalExceptionHandler 处理报错信息给前端
            // 登录日志：【发布失败事件】
            eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_FAIL, e.getMessage(), ip, ua));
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
        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(loginUser.getUser());
        BlogUserLoginVo vo = new BlogUserLoginVo(jwt, userInfoVo);

        // 登录日志：【发布成功事件】
        eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_SUCCESS, SystemConstants.LOG_LOGIN_SUCCESS, ip, ua));

        // 10. 记录登录IP和时间到用户表
        User user = loginUser.getUser();
        user.setLoginIp(ip);
        user.setLoginDate(TimeUtils.getCurrentDate());
        userMapper.updateById(user);

        return ResponseResult.okResult(vo);
    }

    @Override
    public ResponseResult<?> register(BlogUserLoginDto blogUserLoginDto) {
        String username = blogUserLoginDto.getUserName();
        String ip = IpUtils.getIpAddr(request);
        String ua = request.getHeader("User-Agent");

        long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUserName, username));
        if (count > 0) {
            throw new SystemException(AppHttpCodeEnum.USERNAME_EXIST);
        }

        User user = new User();
        user.setUserName(username);
        user.setPassword(passwordEncoder.encode(blogUserLoginDto.getPassWord()));
        user.setNickName(username);
        user.setType(SystemConstants.USER_TYPE_USER);
        user.setStatus(SystemConstants.STATUS_NORMAL);
        user.setAvatar(siteConfigService.imageUrl("avatar/default-avatar.png"));
        user.setLoginIp(ip);
        user.setLoginDate(TimeUtils.getCurrentDate());

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new SystemException(AppHttpCodeEnum.USERNAME_EXIST);
        }

        String userId = user.getId().toString();
        String jwt = jwtUtils.createJwt(userId);
        LoginUser loginUser = new LoginUser(user, null);
        redisCache.setCacheObject(SystemConstants.REDIS_BLOG_LOGIN_KEY + userId, loginUser, 24, TimeUnit.HOURS);

        UserInfoVo userInfoVo = userConverter.usertoUserInfoVo(user);
        BlogUserLoginVo vo = new BlogUserLoginVo(jwt, userInfoVo);

        eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_SUCCESS, "注册并登录成功", ip, ua));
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
