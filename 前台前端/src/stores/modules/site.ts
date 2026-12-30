// src/stores/modules/site.ts
import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { getSiteInfo } from '@/api/site'
import type { SiteInfoVo } from '@/types/entity'

export const useSiteStore = defineStore('site', () => {
    const siteInfo = ref<SiteInfoVo>({
        siteName:"个人博客",
        siteLogo: '',
        imageDomain: '',
        siteFavicon: '',
        siteDescription: '',
        siteKeywords: '',
        authorName: '',
        authorIntro: '',
        icpNumber: '',
        footerText: '',
        githubUrl: '',
        articleCount: 0,
        categoryCount: 0,
        tagCount: 0,
        runningDays: 0,
        totalViews: 0,
        lastUpdateTime: ''
    })

    // 记录是否已经成功加载过，防止重复请求
    const isLoaded = ref(false)

    const fetchSiteInfo = async () => {
        if (isLoaded.value) return

        try {
            const res: any = await getSiteInfo()
            const targetData = res.data ? res.data : res
            if (targetData) {
                siteInfo.value = { ...siteInfo.value, ...targetData }
                isLoaded.value = true
            }
        } catch (error) {
            console.error('获取站点统计信息失败', error)
        }
    }

    const imageUrl = (path: string) => {
        if (siteInfo.value.imageBaseUrl) return siteInfo.value.imageBaseUrl + path
        const host = siteInfo.value.imageDomain
        return host ? 'https://' + host + '/' + path : ''
    }
    const defaultCover = computed(() => imageUrl('note/2026/04/2743b11b712e0ac08722ceb6be684be3.jpg'))

    return { siteInfo, fetchSiteInfo, imageUrl, defaultCover }
})