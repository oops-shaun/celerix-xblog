package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.constants.SystemConstants;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;
import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.vo.BlogUserLoginVo; // 需要新建这个VO
import com.celerix.blog.core.domain.vo.UserInfoVo; // 需要新建
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.exception.SystemException;
import com.celerix.blog.core.service.BlogLoginService;
import com.celerix.blog.core.utils.BeanCopyUtils;
import com.celerix.blog.core.utils.JwtUtils;
import com.celerix.blog.core.utils.RedisCache; // 需要封装一个 Redis 工具类
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class BlogLoginServiceImpl implements BlogLoginService {

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RedisCache redisCache; // 假设你封装了 RedisTemplate

    @Override
    public ResponseResult<?> login(BlogUserLoginDto blogUserLoginDto) {
        // 1. AuthenticationManager 进行用户认证
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(blogUserLoginDto.getUserName(), blogUserLoginDto.getPassword());

        // 【关键点】
        // 如果认证失败（密码错误、用户不存在等），authenticate 方法内部会直接抛出 BadCredentialsException
        // 这个异常会被 GlobalExceptionHandler 捕获，并返回 AppHttpCodeEnum.LOGIN_ERROR
        // 所以这里不需要写 try-catch，也不需要判断 null
        Authentication authenticate = authenticationManager.authenticate(authenticationToken);

        // 2.程 判断认证是否通过 (这步其实是防御性编，实际上上面如果抛异常根本走不到这)
        if (Objects.isNull(authenticate)) {
            // 如果你想手动抛出业务异常，就这样写：
            throw new SystemException(AppHttpCodeEnum.LOGIN_ERROR);
        }

        // 3. 获取认证后的 UserDetails
        LoginUser loginUser = (LoginUser) authenticate.getPrincipal();
        String userId = loginUser.getUser().getId().toString();

        // 4. 生成 JWT
        String jwt = jwtUtils.createJwt(userId);

        // 5. 存入 Redis
        redisCache.setCacheObject(SystemConstants.REDIS_BLOG_LOGIN_KEY + userId, loginUser, 24, TimeUnit.HOURS);

        // 6. 封装响应
        UserInfoVo userInfoVo = BeanCopyUtils.copyBean(loginUser.getUser(), UserInfoVo.class);
        BlogUserLoginVo vo = new BlogUserLoginVo(jwt, userInfoVo);

        return ResponseResult.okResult(vo);
    }

    @Override
    public ResponseResult<?> logout() {
        // 1. 获取 SecurityContextHolder 中的认证信息
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // 2. 解析获取 userid
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        Long userId = loginUser.getUser().getId();

        // 3. 删除 Redis 中的用户信息
        redisCache.deleteObject(SystemConstants.REDIS_BLOG_LOGIN_KEY + userId);

        return ResponseResult.okResult();
    }
}
