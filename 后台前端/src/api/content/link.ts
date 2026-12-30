import request from '../request'
import type { ResponseResult } from '@/types/entity'

// ================= 类型契约 =================
export interface Link {
    id: number
    name: string
    logo: string
    description: string
    address: string
    status: string // '0'通过, '1'未通过, '2'未审核
    createTime?: string
}

export interface LinkQuery {
    pageNum: number
    pageSize: number
    name?: string
    status?: string
}

export interface LinkForm {
    id?: number
    name: string
    logo: string
    description: string
    address: string
    status: string
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
/** 分页查询友链列表 */
export const listLinkApi = (params: LinkQuery) => {
    return request.get<any, ResponseResult<PageVo<Link>>>('/content/link/list', { params })
}

/** 获取友链详情 */
export const getLinkApi = (id: number) => {
    return request.get<any, ResponseResult<LinkForm>>(`/content/link/${id}`)
}

/** 新增友链 */
export const addLinkApi = (data: LinkForm) => {
    return request.post<any, ResponseResult<void>>('/content/link', data)
}

/** 更新友链 */
export const updateLinkApi = (data: LinkForm) => {
    return request.put<any, ResponseResult<void>>('/content/link', data)
}

/** 批量删除友链 */
export const deleteLinkApi = (ids: string) => {
    return request.delete<any, ResponseResult<void>>(`/content/link/${ids}`)
}

/** 修改友链状态 */
export const changeLinkStatusApi = (data: { id: number, status: string }) => {
    return request.put<any, ResponseResult<void>>('/content/link/changeLinkStatus', data)
}