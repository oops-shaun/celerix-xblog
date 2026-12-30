import request from './request';
import type { Result } from '@/types/api';
import type { UserInfo, UpdateUserInfoDto, UpdatePwdDto } from '@/types/entity';

// 获取用户信息
export const getUserInfoApi = () => {
    return request.get<any, Result<UserInfo>>('/user/userInfo');
};

// 更新用户信息
export const updateUserInfoApi = (data: UpdateUserInfoDto) => {
    return request.put<any, Result<any>>('/user/userInfo', data);
};

// 修改密码
export const updatePasswordApi = (data: UpdatePwdDto) => {
    return request.put<any, Result<any>>('/user/password', data);
};

// 上传头像 (严格匹配后端的 avatar 参数)
export const uploadAvatarApi = (formData: FormData) => {
    return request.post<any, Result<string>>('/upload/avatar', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    });
};