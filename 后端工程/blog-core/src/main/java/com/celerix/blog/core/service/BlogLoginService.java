package com.celerix.blog.core.service;

import com.celerix.blog.core.domain.ResponseResult;
import com.celerix.blog.core.domain.dto.BlogUserLoginDto;

public interface BlogLoginService {

    ResponseResult<?> login(BlogUserLoginDto blogUserLoginDto);

    ResponseResult<?> register(BlogUserLoginDto blogUserLoginDto);

    ResponseResult<?> logout();
}
