package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.UpdateUserInfoDto;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.UserInfoVo;


/**
 * 用户表(User)表服务接口
 *
 * @author celerix
 * @since 2025-11-21 22:34:12
 */
public interface UserService extends IService<User> {

    UserInfoVo userInfo();

    boolean updateUserInfoDto(UpdateUserInfoDto updateUserInfoDto);
}

