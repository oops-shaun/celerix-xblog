package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.dto.AddUserDto;
import com.celerix.blog.core.domain.dto.ChangeUserStatusDto;
import com.celerix.blog.core.domain.dto.UpdateUserDto;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.UserDetailVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import com.celerix.blog.core.domain.vo.UserListVo;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserConverter {
    UserConverter INSTANCE = Mappers.getMapper(UserConverter.class);
    
    UserInfoVo usertoUserInfoVo(User user);

    List<UserListVo> toUserListVos(List<User> users);

    UserDetailVo toUserVo(User user);

    User toUser(AddUserDto addUserDto);

    User toUser(UpdateUserDto updateUserDto);

    User toUser(ChangeUserStatusDto changeUserStatusDto);

}
