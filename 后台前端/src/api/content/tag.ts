import request from '../request'
import type { ResponseResult } from '@/types/entity'

// ================= 类型契约 =================
export interface Tag {
    id: number
    name: string
    remark?: string
    createTime?: string
}

export interface TagQuery {
    pageNum: number
    pageSize: number
    name?: string
    remark?: string
}

export interface TagForm {
    id?: number
    name: string
    remark: string
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
/** 分页查询标签列表 */
export const listTagApi = (params: TagQuery) => {
    return request.get<any, ResponseResult<PageVo<Tag>>>('/content/tag/list', { params })
}

/** 获取标签详情 */
export const getTagApi = (id: number) => {
    return request.get<any, ResponseResult<TagForm>>(`/content/tag/${id}`)
}

/** 新增标签 */
export const addTagApi = (data: TagForm) => {
    return request.post<any, ResponseResult<void>>('/content/tag', data)
}

/** 更新标签 */
export const updateTagApi = (data: TagForm) => {
    return request.put<any, ResponseResult<void>>('/content/tag', data)
}

/** 批量删除标签 */
export const deleteTagApi = (ids: string) => {
    return request.delete<any, ResponseResult<void>>(`/content/tag/${ids}`)
}
/** * 查询全部标签 (用于文章发布页面的下拉框展示)
 * 对应后端: @GetMapping("/all")
 */
export const listAllTagApi = () => {
    return request.get<any, ResponseResult<Tag[]>>('/content/tag/all')
}