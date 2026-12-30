import request from './request'
import type {
    AdminUserLoginDto,
    AdminUserLoginVo,
    AdminUserInfoVo,
    ResponseResult
} from '@/types/entity'

/**
 * @description 后台登录，获取 Token
 */
export const loginApi = (data: AdminUserLoginDto) => {
    return request.post<any, ResponseResult<AdminUserLoginVo>>('/admin/login', data)
}

/**
 * @description 获取当前登录用户信息及权限
 */
export const getUserPermsApi = () => {
    return request.get<any, ResponseResult<AdminUserInfoVo>>('/admin/userPerms')
}

/**
 * @description 获取当前用户的动态路由菜单树 (解决动态菜单的核心)
 */
export const getUserRoutersApi = () => {
    // 根据后端返回，data 里装的是 RoutersVo，里面有 menus 集合
    return request.get<any, ResponseResult<any>>('/admin/userRouters')
}

/**
 * @description 退出登录
 */
export const logoutApi = () => {
    return request.post<any, ResponseResult<void>>('/admin/logout')
}