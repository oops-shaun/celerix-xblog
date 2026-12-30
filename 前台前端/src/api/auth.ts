import request from './request';
import type { Result } from '@/types/api';
import type { LoginDto, LoginVo } from '@/types/entity';

// 前台博客登录接口
export const loginApi = (data: LoginDto) => {
    return request.post<any, Result<LoginVo>>('/login', data);
};
// 注册接口
export const registerApi = (data: LoginDto) => {
    return request.post<any, Result<any>>('/register', data);
};
// 退出登录接口
export const logoutApi = () => {
    return request.post<any, Result<any>>('/logout');
};
