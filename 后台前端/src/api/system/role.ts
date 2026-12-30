import request from '../request'
import type { ResponseResult } from '@/types/entity'

// ================= 类型契约 =================
export interface Role {
    id: number
    roleName: string
    roleKey: string
    roleSort: number
    status: string // '0'正常 '1'停用
    remark?: string
    createTime?: string
    menuIds?: number[] // 权限关联的菜单ID
}

export interface RoleQuery {
    pageNum: number
    pageSize: number
    name?: string
    status?: string
}

export interface RoleForm extends Omit<Role, 'id' | 'createTime'> {
    id?: number
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
/** 获取角色分页列表 */
export const listRoleApi = (params: RoleQuery) =>
    request.get<any, ResponseResult<PageVo<Role>>>('/system/role/list', { params })

/** 获取角色详情 */
export const getRoleApi = (roleId: number) =>
    request.get<any, ResponseResult<Role>>(`/system/role/${roleId}`)

/** 新增角色 */
export const addRoleApi = (data: RoleForm) =>
    request.post<any, ResponseResult<void>>('/system/role', data)

/** 修改角色 */
export const updateRoleApi = (data: RoleForm) =>
    request.put<any, ResponseResult<void>>('/system/role', data)

/** 删除角色 */
export const deleteRoleApi = (roleIds: string) =>
    request.delete<any, ResponseResult<void>>(`/system/role/${roleIds}`)

/** 修改角色状态 */
export const changeRoleStatusApi = (data: { id: number, status: string }) =>
    request.put<any, ResponseResult<void>>('/system/role/changeStatus', data)