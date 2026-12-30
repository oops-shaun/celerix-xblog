import request from '../request'
import type { ResponseResult } from '@/types/entity'

// ================= 类型契约 =================
export interface Category {
    id: number
    name: string
    description: string
    status: string // '0'正常 '1'禁用
    articleCount?: number //
    createTime?: string
}

export interface CategoryQuery {
    pageNum: number
    pageSize: number
    name?: string //
    status?: string //
}

export interface CategoryForm {
    id?: number
    name: string
    description: string
    status: string
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
/** 分页查询分类列表 */
export const listCategoryApi = (params: CategoryQuery) => {
    return request.get<any, ResponseResult<PageVo<Category>>>('/content/category/list', { params })
}

/** 获取分类详情 */
export const getCategoryApi = (id: number) => {
    return request.get<any, ResponseResult<CategoryForm>>(`/content/category/${id}`)
}

/** 新增分类 */
export const addCategoryApi = (data: CategoryForm) => {
    return request.post<any, ResponseResult<void>>('/content/category', data)
}

/** 更新分类 */
export const updateCategoryApi = (data: CategoryForm) => {
    return request.put<any, ResponseResult<void>>('/content/category', data)
}

/** 删除分类（支持批量） */
export const deleteCategoryApi = (ids: string) => {
    return request.delete<any, ResponseResult<void>>(`/content/category/${ids}`)
}
/** * 查询所有分类 (用于文章发布页面的下拉框展示)
 * 对应后端: @GetMapping("/all")
 */
export const listAllCategoryApi = () => {
    return request.get<any, ResponseResult<Category[]>>('/content/category/all')
}