import request from '../request'
import type { ResponseResult } from '@/types/entity'
import type { AxiosProgressEvent } from 'axios'

// ================= 类型契约 =================
export interface Article {
    id: number
    title: string
    summary: string
    categoryName: string
    thumbnail: string
    isTop: string
    isComment: string
    status: string
    viewCount: number
    createTime: string
}

export interface ArticleQuery {
    pageNum: number
    pageSize: number
    title?: string
    summary?: string
}

export interface ArticleForm {
    id?: number
    title: string
    content: string
    summary: string
    categoryId: number | null
    tags: number[] // 关联标签ID集合
    thumbnail: string
    isTop: string
    isComment: string
    status: string
}

export interface PageVo<T> {
    rows: T[]
    total: number
}

// ================= API 定义 =================
/** 分页查询文章 */
export const listArticleApi = (params: ArticleQuery) => {
    return request.get<any, ResponseResult<PageVo<Article>>>('/content/article/list', { params })
}

/** 获取文章详情 */
export const getArticleApi = (id: number) => {
    return request.get<any, ResponseResult<any>>(`/content/article/${id}`, { timeout: 60000 })
}

/** 新增文章 */
export const addArticleApi = (data: ArticleForm) => {
    return request.post<any, ResponseResult<void>>('/content/article', data, { timeout: 60000 })
}

/** 修改文章 */
export const updateArticleApi = (data: ArticleForm) => {
    return request.put<any, ResponseResult<void>>('/content/article', data, { timeout: 60000 })
}

/** 批量删除文章 */
export const deleteArticleApi = (ids: string) => {
    return request.delete<any, ResponseResult<void>>(`/content/article/${ids}`)
}

/** 同步文章到 ES */
export const syncArticleToEsApi = () => {
    return request.get<any, ResponseResult<void>>('/content/article/sync-es')
}

/** * 通用图片上传接口 (根据你后端 Controller 调整)
 * 建议后端将 /admin/upload/avatar 改为通用的 /admin/upload/image
 */
export const uploadArticleImageApi = (data: FormData) => {
    return request.post<any, ResponseResult<string>>('/admin/upload/article/image', data, {
        headers: { 'Content-Type': 'multipart/form-data' },
        timeout: 60000
    })
}
