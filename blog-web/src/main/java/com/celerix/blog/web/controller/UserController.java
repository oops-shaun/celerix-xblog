package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.service.UserService;
import com.celerix.blog.core.utils.BeanCopyUtils;
import com.celerix.blog.core.utils.SecurityUtils;
import com.celerix.blog.core.domain.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/userInfo")
    // 查询用户信息
    @SystemLog(businessName = "前台-查询用户信息")
    public ResponseResult<?> userInfo() {
        return ResponseResult.okResult(userService.userInfo());
    }

}
