package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.domain.vo.AdminUserInfoVo;
import com.celerix.blog.core.domain.vo.RoutersVo;

public interface AdminLoginService {

    ResponseResult<?> login(AdminUserLoginDto adminUserLoginDto);

    ResponseResult<?> logout();

    AdminUserInfoVo gerUserInfo();

    RoutersVo gerUserRouters();
}
