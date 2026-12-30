// --- 基础通用返回结构 ---
export interface ResponseResult<T = any> {
    code: number
    msg: string
    data: T
}

// --- 登录请求 DTO ---
export interface AdminUserLoginDto {
    userName: string
    passWord: string
}

// --- 登录返回 VO ---
export interface AdminUserLoginVo {
    token: string
    tokenHead: string
}

// --- 用户信息与权限 VO ---
export interface UserInfoVo {
    id: number | string
    nickName: string
    avatar: string
    userName: string
    phonenumber?: string
    email?: string
    sex?: string
}

export interface AdminUserInfoVo {
    user: UserInfoVo
    roles: string[]
    permissions: string[]
}

export interface UpdateUserInfoDto {
    nickName: string
    avatar: string
    sex: string
    email: string
    phonenumber: string
}

export interface UpdatePwdDto {
    oldPassword: string
    newPassword: string
}