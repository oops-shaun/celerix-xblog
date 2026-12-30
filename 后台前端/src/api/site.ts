import request from './request'
import type { ResponseResult } from '@/types/entity'

export interface SiteInfo {
    siteName?: string
    siteLogo?: string
    siteFavicon?: string
    siteDescription?: string
    siteKeywords?: string
    authorName?: string
    authorIntro?: string
    icpNumber?: string
    footerText?: string
    githubUrl?: string
    articleCount: number
    categoryCount: number
    tagCount: number
    totalViews: number
    todayViews: number
    userCount: number
    runningDays: number
    lastUpdateTime: string
}

export interface SiteConfig {
    siteName?: string
    siteLogo?: string
    siteFavicon?: string
    siteDescription?: string
    siteKeywords?: string
    authorName?: string
    authorIntro?: string
    icpNumber?: string
    footerText?: string
    githubUrl?: string
    extraSocial?: string
    imageDomain?: string
}

/** 获取站点统计信息 */
export const getSiteInfoApi = () => {
    return request.get<any, ResponseResult<SiteInfo>>('/site/info')
}

/** 修改站点名称（已废弃，请使用 updateSiteConfigApi） */
export const updateSiteNameApi = (siteName: string) => {
    return request.put<any, ResponseResult<any>>(`/site/name?siteName=${encodeURIComponent(siteName)}`)
}

/** 获取完整站点配置 */
export const getSiteConfigApi = () => {
    return request.get<any, ResponseResult<SiteConfig>>('/site/config')
}

/** 更新站点配置 */
export const updateSiteConfigApi = (data: SiteConfig) => {
    return request.put<any, ResponseResult<any>>('/site/config', data)
}

/** 上传站点 Logo */
export const uploadSiteLogoApi = (formData: FormData) => {
    return request.post<any, ResponseResult<string>>('/admin/upload/site-logo', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    })
}

/** 上传站点 Favicon */
export const uploadSiteFaviconApi = (formData: FormData) => {
    return request.post<any, ResponseResult<string>>('/admin/upload/site-favicon', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
    })
}

/** 一键更新所有图片链接的域名 */
export const updateImageDomainApi = (imageDomain: string) => {
    return request.put<any, ResponseResult<number>>('/site/image-domain', { imageDomain })
}
