import request from '../request'
import type { ResponseResult } from '@/types/entity'
import type { AxiosProgressEvent } from 'axios'

// ================= 类型契约 =================
export interface User {
    id: number
    userName: string
    nickName: string
    email?: string
    phonenumber?: string
    sex?: string // '0'男 '1'女 '2'未知
    avatar?: string
    status: string // '0'正常 '1'停用
    createTime?: string
    roleIds?: number[]
    loginIp?: string
    loginDate?: string
}

export interface UserQuery {
    pageNum: number
    pageSize: number
    userName?: string
    status?: string
}

export interface UserForm extends Omit<User, 'id' | 'createTime'> {
    id?: number
    roles: [],
    password?: string // 仅新增时有效
}

export interface ChangeUserStatusDto {
    userId: number
    status: string
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
export const listUserApi = (params: UserQuery) => {
    return request.get<any, ResponseResult<PageVo<User>>>('/system/user/list', { params })
}

export const getUserApi = (userId: number) => {
    return request.get<any, ResponseResult<UserForm>>(`/system/user/${userId}`)
}

export const addUserApi = (data: UserForm) => {
    return request.post<any, ResponseResult<void>>('/system/user', data)
}

export const updateUserApi = (data: Partial<UserForm>) => {
    // 根据 UpdateUserDto，修改用户时不需要传 userName 和 password
    return request.put<any, ResponseResult<void>>('/system/user', data)
}

export const deleteUserApi = (userIds: string) => {
    return request.delete<any, ResponseResult<void>>(`/system/user/${userIds}`)
}

export const changeUserStatusApi = (data: ChangeUserStatusDto) => {
    return request.put<any, ResponseResult<void>>('/system/user/changeStatus', data)
}

/**
 * @description 上传头像，支持外接 onUploadProgress 跟踪进度
 */
export const uploadAvatarApi = (data: FormData, onUploadProgress?: (progressEvent: AxiosProgressEvent) => void) => {
    return request.post<any, ResponseResult<string>>('/admin/upload/avatar', data, {
        headers: { 'Content-Type': 'multipart/form-data' },
        onUploadProgress
    })
}

import type { UpdateUserInfoDto, UpdatePwdDto, UserInfoVo } from '@/types/entity'

export const getUserProfileApi = () => {
    return request.get<any, ResponseResult<UserInfoVo>>('/system/user/profile')
}

export const updateUserProfileApi = (data: UpdateUserInfoDto) => {
    return request.put<any, ResponseResult<void>>('/system/user/profile', data)
}

export const updateUserPasswordApi = (data: UpdatePwdDto) => {
    return request.put<any, ResponseResult<void>>('/system/user/profile/password', data)
}