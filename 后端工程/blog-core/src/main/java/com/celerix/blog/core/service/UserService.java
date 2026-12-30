package com.celerix.blog.core.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.celerix.blog.core.domain.dto.*;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.PageVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.domain.vo.UserDetailVo;

import java.util.Set;


/**
 * 用户表(User)表服务接口
 *
 * @author celerix
 * @since 2025-11-21 22:34:12
 */
public interface UserService extends IService<User> {

    UserInfoVo userInfo();

    boolean updateUserInfo(UpdateUserInfoDto updateUserInfoDto);

    PageVo list(Integer pageNum, Integer pageSize, String userName, String status);

    UserDetailVo userDetail(Long userId);

    boolean addUser(AddUserDto addUserDto);

    boolean updateUser(UpdateUserDto updateUserDto);

    boolean deleteUser(Set<Long> userIds);

    boolean changeUserStatus(ChangeUserStatusDto changeUserStatusDto);

    boolean updatePassword(UpdatePwdDto updatePwdDto); // 新增

}

