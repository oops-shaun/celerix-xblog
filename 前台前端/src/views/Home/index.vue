<template>
  <div class="article-list-container">
    <n-infinite-scroll
        :distance="50"
        @load="handleLoadMore"
        class="scroll-area"
    >
      <transition-group name="list-pop" tag="div" class="article-grid">
        <n-card
            v-for="(article, index) in articleList"
            :key="article.id"
            class="article-card"
            :class="{ 'is-dark': themeStore.isDark }"
            content-style="padding: 0"
            hoverable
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
              <div class="title-row">
                <n-tag v-if="article.isTop === '1'" type="error" size="small" round class="pin-badge">
                  置顶
                </n-tag>
                <h2 class="article-title">{{ article.title }}</h2>
              </div>

              <div class="article-meta">
                <span class="meta-item">
                  <n-icon><CalendarOutline /></n-icon>
                  {{ formatDate(article.createTime) }}
                </span>
                <span class="meta-item click-item" @click.stop="goToCategory(article.categoryId || article.category_id, article.categoryName)">
                  <n-icon><FolderOpenOutline /></n-icon>
                  {{ article.categoryName || '默认分类' }}
                </span>
                <span class="meta-item">
                  <n-icon><EyeOutline /></n-icon>
                  {{ article.viewCount || 0 }} 阅读
                </span>
                <span class="meta-item">
                  <n-icon><TimeOutline /></n-icon>
                  {{ calcReadTime(article.wordCount) }}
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
                  <template #icon>
                    <n-icon><PricetagOutline /></n-icon>
                  </template>
                  {{ tag.name || tag }}
                </n-tag>
              </div>
            </div>
          </div>
        </n-card>
      </transition-group>

      <div class="bottom-status">
        <n-spin v-if="loading" size="small" />
        <n-text v-else-if="noMore" depth="3">没有更多文章了~</n-text>
      </div>
    </n-infinite-scroll>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getArticleListApi } from '@/api/article'
import {
  CalendarOutline,
  FolderOpenOutline,
  TimeOutline,
  PricetagOutline,
  EyeOutline
} from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'
import { useMessage } from 'naive-ui'
import { useSiteStore } from '@/stores/modules/site'

const siteStore = useSiteStore()

const themeStore = useThemeStore()
const router = useRouter()
const message = useMessage()

const articleList = ref<any[]>([])
const loading = ref(false)
const noMore = ref(false)
const pageParams = ref({ pageNum: 1, pageSize: 10 })

const formatDate = (dateStr?: string) => {
  if (!dateStr) return '未知时间'
  const date = new Date(dateStr)
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

// 直接接收数字类型的字数
const calcReadTime = (wordCount: number | undefined) => {
  if (!wordCount) return '1 分钟'

  // 1. 算出总分钟数
  const totalMinutes = Math.ceil(wordCount / 300)

  // 2. 小于 1 小时，直接显示分钟
  if (totalMinutes < 60) {
    return `${totalMinutes} 分钟`
  }

  // 3. 大于等于 1 小时，进行转换
  const hours = Math.floor(totalMinutes / 60)
  const remainMins = totalMinutes % 60

  // 如果正好是整数小时
  if (remainMins === 0) {
    return `${hours} 小时`
  }

  // 有零头的情况
  return `${hours} 小时 ${remainMins} 分钟`
}

const goToDetail = (id: number) => router.push(`/Article/${id}`)

const goToCategory = (id: number | string | undefined, name: string | undefined) => {
  const targetName = name || '默认分类'

  // 核心修改：改为 REST 路径参数
  router.push({
    path: `/category/${id}`, // 路径变为 /category/1
    state: { name: targetName } // 名字通过 state 传递，用于目标页顶部显示
  }).then(() => {
    // 滚动到顶部
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  }).catch(err => {
    message.error('跳转失败')
    console.error(err)
  })
}


const goToTag = (id: number | string | undefined, name: string | undefined) => {
  const targetName = name || '默认标签'

  router.push({
    path: `/tag/${id}`, // 路径变为 /tag/1
    state: {name: targetName}
  }).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({top: 0, behavior: 'smooth'})
  })
}

const fetchArticles = async () => {
  if (loading.value || noMore.value) return
  loading.value = true
  try {
    const res = await getArticleListApi(pageParams.value.pageNum, pageParams.value.pageSize)
    const { rows, total } = res.data
    if (rows && rows.length > 0) {
      articleList.value.push(...rows)
      pageParams.value.pageNum++
    }
    if (articleList.value.length >= total) {
      noMore.value = true
    }
  } catch (error) {
    console.error('获取文章列表失败:', error)
  } finally {
    loading.value = false
  }
}

const handleLoadMore = () => fetchArticles()
onMounted(() => fetchArticles())
</script>

<style scoped>
.article-list-container { display: flex; flex-direction: column; }
.scroll-area { -ms-overflow-style: none; scrollbar-width: none; }
.scroll-area::-webkit-scrollbar { display: none; }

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

.article-grid { display: flex; flex-direction: column; gap: 20px; padding: 0 4px 20px; }

@media (max-width: 480px) {
  .article-grid {
    gap: 16px;
    padding: 0 2px 16px;
  }
  .bottom-status {
    padding: 20px 0;
  }
}

/* ======================== 卡片布局 ======================== */
.article-card {
  border-radius: 12px;
  overflow: hidden;
  transition: transform 0.3s ease, box-shadow 0.3s ease;
  cursor: pointer;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.04);
}
.article-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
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

/* 图片侧 */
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

/* 文字侧 */
.card-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 20px 24px;
}

/* 标题 */
.title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.pin-badge {
  flex-shrink: 0;
}
.article-title {
  margin: 0;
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
.article-card:hover .article-title {
  color: v-bind('themeStore.primaryColor') !important;
}

/* 元信息 */
.article-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 16px;
  color: var(--n-text-color-3);
  font-size: 13px;
  margin-bottom: 12px;
}
.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
.meta-item .n-icon {
  display: flex;
  align-items: center;
}

/* 摘要 */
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

/* 标签区 */
.card-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: auto;
}

/* ======================== 移动端 ======================== */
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

.bottom-status { text-align: center; padding: 30px 0; }

.list-pop-enter-active { animation: popIn 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) both; }
.list-pop-leave-active { transition: all 0.3s ease; }
.list-pop-leave-to { opacity: 0; transform: scale(0.9); }
@keyframes popIn { 0% { opacity: 0; transform: translateY(40px) scale(0.9); } 100% { opacity: 1; transform: translateY(0) scale(1); } }
</style>