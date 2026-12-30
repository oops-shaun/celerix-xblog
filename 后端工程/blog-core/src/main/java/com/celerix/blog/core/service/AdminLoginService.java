package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.AdminUserLoginDto;
import com.celerix.blog.core.domain.vo.AdminUserInfoVo;
import com.celerix.blog.core.domain.vo.AdminUserLoginVo;
import com.celerix.blog.core.domain.vo.RoutersVo;

public interface AdminLoginService {

    AdminUserLoginVo login(AdminUserLoginDto dto);

    AdminUserInfoVo getUserPerms();

    RoutersVo getUserRouters();

    ResponseResult<?> logout();
}

