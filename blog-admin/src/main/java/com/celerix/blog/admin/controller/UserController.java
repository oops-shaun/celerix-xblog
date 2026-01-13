package com.celerix.blog.admin.controller;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AddUserDto;
import com.celerix.blog.core.domain.dto.ChangeLinkStatusDto;
import com.celerix.blog.core.domain.dto.ChangeUserStatusDto;
import com.celerix.blog.core.domain.dto.UpdateUserDto;
import com.celerix.blog.core.enums.AppHttpCodeEnum;
import com.celerix.blog.core.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiImplicitParam;
import io.swagger.annotations.ApiImplicitParams;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@RestController
@RequiredArgsConstructor
@RequestMapping("/system/user")
@Api(tags = "用户管理")
public class UserController {

    private final UserService userService;

    @GetMapping("/list")
    @ApiOperation(value = "分页查询用户列表")
    @ApiImplicitParams({
            @ApiImplicitParam(name = "pageNum", value = "页号"),
            @ApiImplicitParam(name = "pageSize", value = "每页条数"),
    }
    )
    public ResponseResult<?> list(Integer pageNum, Integer pageSize) {
        return ResponseResult.okResult(userService.list(pageNum, pageSize));
    }
    @GetMapping("{userId}")
    public ResponseResult<?> userDetail(@PathVariable Long userId) {
        return ResponseResult.okResult(userService.userDetail(userId));
    }

    @PostMapping()
    public ResponseResult<?> addUser(@RequestBody @Validated AddUserDto addUserDto) {
        return userService.addUser(addUserDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @PutMapping
    public ResponseResult<?> updateUser(@RequestBody @Validated UpdateUserDto updateUserDto) {
        return userService.updateUser(updateUserDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

    @DeleteMapping("/{userIds}")
    public ResponseResult<?> deleteUser(@PathVariable Set<Long> userIds) {
        return userService.deleteUser(userIds)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }
    @PutMapping("/changeStatus")
    public ResponseResult<?> changeUserStatus(@RequestBody @Validated ChangeUserStatusDto changeUserStatusDto) {
        return userService.changeUserStatus(changeUserStatusDto)?ResponseResult.okResult():ResponseResult.errorResult(AppHttpCodeEnum.SYSTEM_ERROR);
    }

}
