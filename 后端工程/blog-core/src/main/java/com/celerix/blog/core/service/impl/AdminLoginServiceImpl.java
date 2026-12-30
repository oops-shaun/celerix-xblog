package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.Menu;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.*;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.event.LoginEvent;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.AdminLoginService;
import com.celerix.blog.core.service.UserService;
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

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class AdminLoginServiceImpl implements AdminLoginService {

    private static final Logger log = LoggerFactory.getLogger(AdminLoginServiceImpl.class);
    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisCache redisCache; // 假设你封装了 RedisTemplate
    private final ApplicationEventPublisher eventPublisher;
    private final HttpServletRequest request;
    private final MenuServiceImpl menuService;
    private final RoleServiceImpl roleService;
    private final UserService userService;

    @Override
    public AdminUserLoginVo login(AdminUserLoginDto adminUserLoginDto) {
        // 登录日志：提前获取环境信息 (在主线程获取，因为异步线程拿不到 Request)
        String ip = IpUtils.getIpAddr(request);
        String ua = request.getHeader("User-Agent");
        // ============================================

        String username = adminUserLoginDto.getUserName();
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
                    new UsernamePasswordAuthenticationToken(username, adminUserLoginDto.getPassWord());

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
                throw new SystemException(AppHttpCodeEnum.LOGIN_ERROR,errorMsg);
            }
            // 继续抛出异常，让 GlobalExceptionHandler 处理报错信息给前端
            // 登录日志：【发布失败事件】
            eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_FAIL, e.getMessage(), ip, ua));
            throw new SystemException(AppHttpCodeEnum.SYSTEM_ERROR);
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
        if (!loginUser.canAccessAdmin()) {
            String msg = "当前账号没有后台访问权限";
            eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_FAIL, msg, ip, ua));
            throw new SystemException(AppHttpCodeEnum.NO_OPERATOR_AUTH, msg);
        }
        String userId = loginUser.getUser().getId().toString();

        // 7. 生成 JWT
        String jwt = jwtUtils.createJwt(userId);

        // 8. 存入 Redis (登录状态)
        redisCache.setCacheObject(SystemConstants.REDIS_ADMIN_LOGIN_KEY + userId, loginUser, 24, TimeUnit.HOURS);

        // 9. 封装响应
        AdminUserLoginVo vo = new AdminUserLoginVo();
        vo.setToken(jwt);
        vo.setTokenHead("Bearer "); // 建议加上前缀

        // 登录日志：【发布成功事件】
        eventPublisher.publishEvent(new LoginEvent(username, SystemConstants.LOG_SUCCESS, SystemConstants.LOG_LOGIN_SUCCESS, ip, ua));

        // 10. 记录登录IP
        User user = loginUser.getUser();
        user.setLoginIp(ip);  // 更新最后登录IP
        user.setLoginDate(TimeUtils.getCurrentDate());  // 更新最后登录时间

        // 保存到数据库
        userService.updateById(user);  // 假设你有一个 userService 来更新用户数据

        return vo;
    }

    @Override
    public ResponseResult<?> logout() {
        Authentication authentication = SecurityUtils.getAuthentication();
        if (authentication != null) {
            try {
                LoginUser loginUser = (LoginUser) authentication.getPrincipal();
                Long userId = loginUser.getUser().getId();

                redisCache.deleteObject(SystemConstants.REDIS_ADMIN_LOGIN_KEY + userId);

            } catch (Exception e) {
                log.warn(SystemConstants.LOG_LOGOUT_FAIL);
            }
        }
        return ResponseResult.okResult();
    }

    @Override
    public AdminUserInfoVo getUserPerms() {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        Long userId = loginUser.getUser().getId();
        // 权限
        Set<String> perms = SecurityUtils.isAdmin(userId)
                ? menuService.selectPermsByUserId(userId) : loginUser.getPermissions();
        // 角色
        Set<String> roleKeys = roleService.selectRoleKeyByUserId(userId);
        // 基本信息
        UserInfoVo userInfoVo = userService.userInfo();
        // 封装为Vo
        AdminUserInfoVo adminUserInfoVo = new AdminUserInfoVo(userInfoVo, perms, roleKeys);
        return adminUserInfoVo;
    }

    @Override
    public RoutersVo getUserRouters() {
    // 获取当前登录的用户
        Long userId = SecurityUtils.getUserId();
        // 查询menu 结果是tree的形式
        Set<Menu> menus = menuService.selectRouterMenuTreeByUserId(userId);
        RoutersVo routersVo = new RoutersVo(menus);
        return routersVo;
    }
}
