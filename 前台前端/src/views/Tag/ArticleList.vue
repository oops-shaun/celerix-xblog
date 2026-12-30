<template>
  <div class="tag-article-page">

    <!-- ================= 顶部路径卡片 ================= -->
    <n-card class="path-card widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" hoverable>
      <div class="path-content">
        <n-icon :color="themeStore.primaryColor" size="22"><PricetagOutline /></n-icon>
        <span class="path-text">
          <span class="nav-link" @click="goToTags">标签</span>
          <span class="divider">/</span>
          <span class="highlight">{{ tagName }}</span>
        </span>
      </div>
    </n-card>

    <!-- ================= 底部无限滚动文章列表 ================= -->
    <n-infinite-scroll
        :distance="50"
        @load="handleLoadMore"
        class="scroll-area"
    >
      <transition-group name="list-pop" tag="div" class="article-grid">
        <n-card
            v-for="(article, index) in articleList"
            :key="article.id"
            class="article-card widget-card"
            :class="{ 'is-dark': themeStore.isDark }"
            hoverable
            content-style="padding: 0"
            @click="goToDetail(article.id)"
        >
          <div class="card-row" :class="index % 2 === 0 ? 'img-left' : 'img-right'">
            <div class="card-img">
              <img
                  :src="article.thumbnail || siteStore.defaultCover"
                  alt="cover"
              />
            </div>
            <div class="card-body">
              <h2 class="article-title">{{ article.title }}</h2>

              <div class="article-meta">
                <span class="meta-item">
                  <n-icon><CalendarOutline /></n-icon>
                  {{ formatDate(article.createTime) }}
                </span>
                <span class="meta-item click-item" @click.stop="goToCategory(article.categoryId, article.categoryName)">
                  <n-icon><FolderOpenOutline /></n-icon>
                  {{ article.categoryName || '未分类' }}
                </span>
                <span class="meta-item">
                  <n-icon><EyeOutline /></n-icon>
                  {{ article.viewCount || 0 }}
                </span>
                <span class="meta-item">
                  <n-icon><TimeOutline /></n-icon>
                  {{ calcReadTime(article.summary) }} 分钟
                </span>
              </div>

              <p class="article-summary">{{ article.summary }}</p>

              <div class="card-tags" v-if="article.tags && article.tags.length > 0">
                <n-tag
                    v-for="tag in article.tags"
                    :key="tag.id || tag"
                    size="small"
                    type="primary"
                    round
                    :bordered="false"
                    class="tag-item"
                    @click.stop="goToTag(tag.id, tag.name)"
                >
                  <template #icon><n-icon><PricetagOutline /></n-icon></template>
                  {{ tag.name || tag }}
                </n-tag>
              </div>
            </div>
          </div>
        </n-card>
      </transition-group>

      <div class="bottom-status">
        <n-spin v-if="loading" size="small" />
        <n-text v-else-if="noMore" depth="3">———— 我是底线 ————</n-text>
      </div>
    </n-infinite-scroll>
  </div>
</template>

<script setup lang="ts">
import { getArticleListByTagIdApi } from '@/api/article'
import { ref, computed, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  PricetagOutline, FolderOpenOutline, CalendarOutline,
  EyeOutline, TimeOutline
} from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'
import { useSEO } from '@/composables/useSEO'
import { useSiteStore } from '@/stores/modules/site'

const siteStore = useSiteStore()

const route = useRoute()
const router = useRouter()
const themeStore = useThemeStore()

const tagName = history.state?.name

if (tagName) {
  useSEO({ title: tagName, type: 'website' })
}

const articleList = ref<any[]>([])
const loading = ref(false)
const noMore = ref(false)
const pageParams = ref({ pageNum: 1, pageSize: 10 })

const formatDate = (dateStr?: string) => {
  if (!dateStr) return '未知'
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

const calcReadTime = (text: string) => Math.ceil((text?.length || 0) / 300) || 1

const scrollToTop = () => {
  document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
}

const goToTags = () => { router.push('/tags').then(() => scrollToTop()) }
const goToDetail = (id: number) => { router.push({ path: `/Article/${id}`, query: { tagId: route.params.id } }).then(() => scrollToTop()) }
const goToCategory = (id: number, name: string) => {
  router.push({
    path: `/category/${id}`, // 路径上只暴露 ID
    state: { name: name } // 名字藏在 state 里带给目标页
  }).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  })
}

const goToTag = (id: number, name: string) => {
  router.push({
    path: `/tag/${id}`, // 路径上只暴露 ID
    state: { name: name } // 名字藏在 state 里带给目标页
  }).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  })
}

const fetchArticles = async (isReset = false) => {
  if (isReset) {
    pageParams.value.pageNum = 1
    articleList.value = []
    noMore.value = false
  }

  if (loading.value || noMore.value) return
  loading.value = true

  try {
    // 2. 提取标签 ID
    const tagId = Number(route.params.id)
    if (!tagId) return

    // 3. 调用标签专用接口
    const res = await getArticleListByTagIdApi(tagId, pageParams.value.pageNum, pageParams.value.pageSize)
    const { rows, total } = res.data

    if (rows && rows.length > 0) {
      articleList.value.push(...rows) // 彻底删除 filter
      pageParams.value.pageNum++
    }

    if (articleList.value.length >= total || rows.length === 0) {
      noMore.value = true
    }
  } catch (error) {
    console.error('获取标签文章失败:', error)
  } finally {
    loading.value = false
  }
}

const handleLoadMore = () => fetchArticles()

watch(() => route.params.name, (newName) => {
  if (route.name === 'TagDetail' && newName) {
    fetchArticles(true)
  }
})

onMounted(() => fetchArticles(true))
</script>

<style scoped>
.tag-article-page { display: flex; flex-direction: column; gap: 24px; }

/* 路径卡片 */
.widget-card { border-radius: 12px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04); }
.widget-card.is-dark { box-shadow: none; border: 1px solid var(--n-border-color); }
.path-card { padding: 8px 4px; }
.path-content { display: flex; align-items: center; gap: 12px; font-size: 1.1rem; font-weight: bold; }
.path-text { color: var(--n-text-color-3); display: flex; align-items: center; gap: 10px; }

.nav-link { cursor: pointer; transition: color 0.3s ease; }
.nav-link:hover { color: v-bind('themeStore.primaryColor'); }
.divider { color: var(--n-border-color); font-weight: normal; }
.highlight { color: v-bind('themeStore.primaryColor'); font-size: 1.2rem; }

/* 文章卡片 */
.scroll-area { -ms-overflow-style: none; scrollbar-width: none; }
.scroll-area::-webkit-scrollbar { display: none; }
.article-grid { display: flex; flex-direction: column; gap: 20px; padding-bottom: 20px; }

.article-card {
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  border-radius: 12px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}
.article-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.06);
}
.article-card :deep(.n-card) {
  padding: 0 !important;
}
.article-card :deep(.n-card__content) {
  padding: 0 !important;
}

.card-row {
  display: flex;
  gap: 0;
  height: 250px;
}
.card-row.img-right {
  flex-direction: row-reverse;
}

.card-img {
  width: 44%;
  flex-shrink: 0;
  overflow: hidden;
}
.card-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}
.article-card:hover .card-img img {
  transform: scale(1.05);
}

.card-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 20px 24px;
}

.article-title {
  margin: 0 0 10px 0;
  font-size: clamp(17px, 3vw, 22px);
  font-weight: 600;
  line-height: 1.4;
  color: var(--n-text-color);
  transition: color 0.3s;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.article-card:hover .article-title { color: v-bind('themeStore.primaryColor') !important; }

.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  color: var(--n-text-color-3);
  font-size: 13px;
  margin-bottom: 12px;
}
.meta-item { display: inline-flex; align-items: center; gap: 4px; line-height: 1; }
.meta-item .n-icon { display: flex; align-items: center; transform: translateY(-1px); }

.article-summary {
  color: var(--n-text-color-3);
  font-size: 14px;
  line-height: 1.7;
  margin: 0 0 14px 0;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: auto;
}

@media (max-width: 768px) {
  .card-row,
  .card-row.img-right {
    flex-direction: column;
    gap: 0;
    height: auto;
  }
  .card-img {
    width: 100%;
    aspect-ratio: 2 / 1;
    border-radius: 0;
  }
  .card-body {
    justify-content: flex-start;
  }
}

/* 1. 普通文字点击项（如分类名）：保持纯文字变色 */
.click-item {
  cursor: pointer;
  transition: color 0.3s ease;
}
.click-item:hover {
  color: v-bind('themeStore.primaryColor') !important;
}

/* 标签悬浮动效：只过渡位移和阴影，颜色瞬间切换避免方形残留 */
.tag-item {
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.tag-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.tag-item:hover,
.tag-item:hover :deep(.n-icon),
.tag-item:hover :deep(.n-tag__icon) {
  background-color: v-bind('themeStore.primaryColor') !important;
  color: #ffffff !important;
}

.is-dark .tag-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);
}
.bottom-status { text-align: center; padding: 30px 0; }

.list-pop-enter-active { animation: popIn 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) both; }
.list-pop-leave-active { transition: all 0.3s ease; }
.list-pop-leave-to { opacity: 0; transform: scale(0.9); }
@keyframes popIn {
  0% { opacity: 0; transform: translateY(40px) scale(0.9); }
  100% { opacity: 1; transform: translateY(0) scale(1); }
}
</style>