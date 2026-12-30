package com.celerix.blog.web.controller;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.UpdatePwdDto;
import com.celerix.blog.core.domain.dto.UpdateUserInfoDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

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

    @PutMapping("/userInfo")
    // 查询用户信息
    @SystemLog(businessName = "前台-更新用户信息")
    public ResponseResult<?> updateUserInfo(@RequestBody @Validated UpdateUserInfoDto updateUserInfoDto) {
        return userService.updateUserInfo(updateUserInfoDto)? ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
    @PutMapping("/password")
    @SystemLog(businessName = "前台-修改用户密码")
    public ResponseResult<?> updatePassword(@RequestBody @Validated UpdatePwdDto updatePwdDto) {
        return userService.updatePassword(updatePwdDto) ? ResponseResult.okResult() : ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
