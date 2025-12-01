package com.celerix.blog.core.convert;

import com.celerix.blog.core.domain.entity.LoginUser;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.domain.vo.BlogUserLoginVo;
import com.celerix.blog.core.domain.vo.UserInfoVo;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface UserConverter {
    UserConverter INSTANCE = Mappers.getMapper(UserConverter.class);


    UserInfoVo loginUsertoUserInfoVo(LoginUser loginUser);
    UserInfoVo usertoUserInfoVo(User user);

}
