import { computed, toRef } from 'vue'
import { useHead } from '@vueuse/head'
import { useSiteStore } from '@/stores/modules/site'

export interface SEOOptions {
  title?: string
  description?: string
  keywords?: string
  image?: string
  type?: 'website' | 'article'
  publishedTime?: string
  modifiedTime?: string
  tags?: string[]
  jsonLd?: Record<string, any>
}

export function useSEO(options: SEOOptions = {}) {
  const siteStore = useSiteStore()
  const site = siteStore.siteInfo

  useHead(computed(() => {
    const siteName = site.siteName || '个人博客'
    const title = options.title ? `${options.title} | ${siteName}` : siteName
    const description = options.description || site.siteDescription || ''
    const keywords = options.keywords || site.siteKeywords || ''
    const image = options.image || site.siteLogo || ''
    const url = window.location.href
    const type = options.type || 'website'

    return {
      title,
      meta: [
        { name: 'description', content: description },
        { name: 'keywords', content: keywords },
        { property: 'og:title', content: title },
        { property: 'og:description', content: description },
        { property: 'og:image', content: image },
        { property: 'og:url', content: url },
        { property: 'og:type', content: type },
        { property: 'og:site_name', content: siteName },
        { name: 'twitter:card', content: 'summary_large_image' },
        { name: 'twitter:title', content: title },
        { name: 'twitter:description', content: description },
        { name: 'twitter:image', content: image },
      ],
      link: [
        { rel: 'canonical', href: url },
      ],
      script: options.jsonLd ? [{
        type: 'application/ld+json',
        children: JSON.stringify(options.jsonLd),
      }] : [],
    }
  }))
}

export function articleJsonLd(article: {
  title: string
  summary?: string
  thumbnail?: string
  createTime?: string
  modifiedTime?: string
  categoryName?: string
  tags?: { name: string }[]
}) {
  return {
    '@context': 'https://schema.org',
    '@type': 'Article',
    headline: article.title,
    description: article.summary || '',
    image: article.thumbnail || '',
    datePublished: article.createTime || '',
    dateModified: article.modifiedTime || article.createTime || '',
    articleSection: article.categoryName || '',
    keywords: article.tags?.map(t => t.name).join(',') || '',
  }
}
