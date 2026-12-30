// src/api/site.ts
import request from './request'
import type { SiteInfoVo } from '@/types/entity'

/**
 * 获取全站统计信息
 */
export function getSiteInfo() {
    return request.get('/site/info')
}