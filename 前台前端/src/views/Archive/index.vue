<template>
  <div class="archive-container">
    <n-spin :show="loading">
      <transition-group name="fade-slide" tag="div" class="archive-list">
        <n-card
            v-for="year in sortedYears"
            :key="year"
            class="widget-card archive-year-card"
            :class="{ 'is-dark': themeStore.isDark }"
            :bordered="false"
            hoverable>

          <template #header>
            <div class="card-header-title" @click="toggleYear(year)">
              <n-icon :component="ChevronForward" size="20" class="chevron" :class="{ expanded: !collapsedYears.has(year) }" />
              <n-icon :component="CalendarOutline" size="24" />
              <span>{{ year }} 年</span>
              <span class="header-count">{{ totalArticlesInYear(year) }} 篇</span>
            </div>
          </template>

          <transition
            @before-enter="onBeforeEnter"
            @enter="onEnter"
            @after-enter="onAfterEnter"
            @before-leave="onBeforeLeave"
            @leave="onLeave"
            @after-leave="onAfterLeave"
            :css="false"
          >
            <div v-show="!collapsedYears.has(year)" :data-collapse="`year-${year}`">
              <div v-for="month in sortedMonths(year)" :key="`${year}-${month}`" class="month-section">
                <div class="month-header" @click="toggleMonth(year, month)">
                  <n-icon :component="ChevronForward" size="14" class="chevron chevron-sm" :class="{ expanded: !collapsedMonths.has(`${year}-${month}`) }" />
                  <n-icon :component="TimeOutline" size="16" />
                  <span>{{ month }} 月</span>
                  <span class="month-count">{{ groupedArticles[year]![month]!.length }} 篇</span>
                </div>

                <transition
                  @before-enter="onBeforeEnter"
                  @enter="onEnter"
                  @after-enter="onAfterEnter"
                  @before-leave="onBeforeLeave"
                  @leave="onLeave"
                  @after-leave="onAfterLeave"
                  :css="false"
                >
                  <n-timeline v-show="!collapsedMonths.has(`${year}-${month}`)" :data-collapse="`month-${year}-${month}`">
                    <n-timeline-item
                        v-for="article in groupedArticles[year]![month]"
                        :key="article.id"
                        :color="themeStore.primaryColor"
                        :time="formatDay(article.createTime)"
                    >
                      <template #header>
                        <div class="article-title" @click="goToArticle(article.id)">
                          {{ article.title }}
                        </div>
                      </template>
                      <template #default>
                        <div class="article-meta">
                          <div class="meta-item category" v-if="article.categoryName" @click.stop="goToCategory(article.categoryId, article.categoryName)">
                            <n-icon :component="FolderOpenOutline" />
                            <span>{{ article.categoryName }}</span>
                          </div>

                          <div class="meta-item tags" v-if="article.tags && article.tags.length">
                            <n-icon :component="PricetagOutline" />
                            <div class="tag-list">
                              <n-tag
                                  v-for="tag in article.tags"
                                  :key="tag.id"
                                  size="small"
                                  type="primary"
                                  :bordered="false"
                                  class="clickable-tag"
                                  @click.stop="goToTag(tag.id, tag.name)"
                              >
                                {{ tag.name }}
                              </n-tag>
                            </div>
                          </div>
                        </div>
                      </template>
                    </n-timeline-item>
                  </n-timeline>
                </transition>
              </div>
            </div>
          </transition>
        </n-card>
      </transition-group>

      <n-empty v-if="!loading && sortedYears.length === 0" description="暂无记录" class="empty-state" />
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { shallowRef, ref, computed, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { CalendarOutline, FolderOpenOutline, PricetagOutline, TimeOutline, ChevronForward } from '@vicons/ionicons5'
import { getArticleListApi } from '@/api/article'
import { useThemeStore } from '@/stores/modules/theme'
import type { Article } from '@/types/entity'

const router = useRouter()
const themeStore = useThemeStore()

const loading = ref(true)
const articleList = shallowRef<Article[]>([])

const collapsedYears = reactive(new Set<string>())
const collapsedMonths = reactive(new Set<string>())

const toggleYear = (year: string) => {
  if (collapsedYears.has(year)) {
    collapsedYears.delete(year)
  } else {
    collapsedYears.add(year)
  }
}

const toggleMonth = (year: string, month: string) => {
  const key = `${year}-${month}`
  if (collapsedMonths.has(key)) {
    collapsedMonths.delete(key)
  } else {
    collapsedMonths.add(key)
  }
}

const totalArticlesInYear = (year: string) => {
  let count = 0
  const months = groupedArticles.value[year]
  if (months) {
    for (const m of Object.values(months)) {
      count += m.length
    }
  }
  return count
}

const fetchArchives = async () => {
  loading.value = true
  try {
    const res = await getArticleListApi(1, 1000)
    if (res.code === 200) {
      const rows = (res.data.rows || []) as Article[]
      rows.sort((a, b) => new Date(b.createTime).getTime() - new Date(a.createTime).getTime())
      articleList.value = rows
    }
  } catch (error) {
    console.error('获取归档列表失败:', error)
  } finally {
    loading.value = false
  }
}

const groupedArticles = computed(() => {
  return articleList.value.reduce((acc, article) => {
    if (!article.createTime) return acc
    const date = new Date(article.createTime)
    const year = date.getFullYear().toString()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    ;(acc[year] || (acc[year] = {}))[month] || (acc[year][month] = [])
    acc[year]![month]!.push(article)
    return acc
  }, {} as Record<string, Record<string, Article[]>>)
})

const sortedYears = computed(() => {
  return Object.keys(groupedArticles.value).sort((a, b) => Number(b) - Number(a))
})

const sortedMonths = (year: string) => {
  return Object.keys(groupedArticles.value[year] || {}).sort((a, b) => Number(b) - Number(a))
}

const formatDay = (dateString: string) => {
  if (!dateString) return ''
  const date = new Date(dateString)
  return `${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

// ===================== 折叠动画 (JS 钩子) =====================
const ANIM_DURATION = 300

const onBeforeEnter = (el: Element) => {
  const htmlEl = el as HTMLElement
  htmlEl.style.height = '0'
  htmlEl.style.opacity = '0'
  htmlEl.style.overflow = 'hidden'
}

const onEnter = (el: Element, done: () => void) => {
  const htmlEl = el as HTMLElement
  // 下一帧再触发过渡，确保初始状态已渲染
  requestAnimationFrame(() => {
    const targetHeight = htmlEl.scrollHeight
    htmlEl.style.transition = `height ${ANIM_DURATION}ms cubic-bezier(0.25, 0.1, 0.25, 1), opacity ${ANIM_DURATION}ms ease`
    htmlEl.style.height = `${targetHeight}px`
    htmlEl.style.opacity = '1'
  })
  const onDone = () => {
    htmlEl.removeEventListener('transitionend', onDone)
    done()
  }
  htmlEl.addEventListener('transitionend', onDone)
}

const onAfterEnter = (el: Element) => {
  const htmlEl = el as HTMLElement
  htmlEl.style.transition = ''
  htmlEl.style.height = 'auto'
  htmlEl.style.opacity = ''
  htmlEl.style.overflow = ''
}

const onBeforeLeave = (el: Element) => {
  const htmlEl = el as HTMLElement
  // 先锁定当前高度
  htmlEl.style.height = `${htmlEl.scrollHeight}px`
  htmlEl.style.opacity = '1'
  htmlEl.style.overflow = 'hidden'
  // 强制回流以捕获当前值
  htmlEl.getBoundingClientRect()
}

const onLeave = (el: Element, done: () => void) => {
  const htmlEl = el as HTMLElement
  requestAnimationFrame(() => {
    htmlEl.style.transition = `height ${ANIM_DURATION}ms cubic-bezier(0.25, 0.1, 0.25, 1), opacity ${ANIM_DURATION}ms ease`
    htmlEl.style.height = '0'
    htmlEl.style.opacity = '0'
  })
  const onDone = () => {
    htmlEl.removeEventListener('transitionend', onDone)
    done()
  }
  htmlEl.addEventListener('transitionend', onDone)
}

const onAfterLeave = (el: Element) => {
  const htmlEl = el as HTMLElement
  htmlEl.style.transition = ''
  htmlEl.style.height = ''
  htmlEl.style.opacity = ''
  htmlEl.style.overflow = ''
}

const scrollToTop = () => {
  document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
}

const goToArticle = (id: number) => {
  router.push(`/Article/${id}`).then(scrollToTop)
}

const goToCategory = (id: number, categoryName: string) => {
  router.push({
    path: `/category/${id}`,
    state: { name: categoryName }
  }).then(scrollToTop)
}

const goToTag = (id: number, tagName: string) => {
  router.push({
    path: `/tag/${id}`,
    state: { name: tagName }
  }).then(scrollToTop)
}

onMounted(fetchArchives)
</script>

<style scoped>
.archive-container { display: flex; flex-direction: column; gap: 24px; }
.archive-list { display: flex; flex-direction: column; gap: 24px; }

.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}
.widget-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.card-header-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: bold;
  font-size: 1.15rem;
  line-height: 1;
  cursor: pointer;
  user-select: none;
}
.card-header-title .n-icon { display: flex; align-items: center; color: v-bind('themeStore.primaryColor'); transition: color 0.4s; }
.header-count { margin-left: auto; font-size: 0.8rem; font-weight: 400; color: var(--n-text-color-3); }

.chevron { transition: transform 0.3s ease; flex-shrink: 0; }
.chevron.expanded { transform: rotate(90deg); }
.chevron-sm { transition: transform 0.25s ease; }
.chevron-sm.expanded { transform: rotate(90deg); }

.month-section { margin-top: 16px; }
.month-section + .month-section { margin-top: 20px; }

.month-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  font-size: 0.95rem;
  color: var(--n-text-color-2);
  margin-bottom: 12px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--n-border-color);
  cursor: pointer;
  user-select: none;
  transition: color 0.2s;
}
.month-header:hover { color: v-bind('themeStore.primaryColor'); }
.month-header .n-icon { display: flex; align-items: center; color: v-bind('themeStore.primaryColor'); }
.month-count { margin-left: auto; font-size: 0.8rem; font-weight: 400; color: var(--n-text-color-3); }

.article-title {
  font-size: 1.05rem;
  font-weight: 500;
  cursor: pointer;
  color: inherit;
  transition: color 0.3s ease;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.article-title:hover { color: v-bind('themeStore.primaryColor') !important; }

.article-meta { display: flex; align-items: center; gap: 16px; margin-top: 4px; color: var(--n-text-color-3); font-size: 0.85rem; }
.meta-item { display: flex; align-items: center; gap: 4px; cursor: pointer; transition: color 0.3s ease; }
.meta-item:hover { color: v-bind('themeStore.primaryColor') !important; }
.meta-item .n-icon { display: flex; align-items: center; }

.tag-list { display: flex; gap: 6px; align-items: center; flex-wrap: wrap; }
.clickable-tag { cursor: pointer; }
.empty-state { margin-top: 60px; }

@media (max-width: 640px) {
  .article-title {
    white-space: normal;
  }
}

@media (max-width: 480px) {
  .archive-list {
    gap: 16px;
  }
  .card-header-title {
    font-size: 1rem;
  }
  .article-title {
    font-size: 0.95rem;
  }
  .article-meta {
    font-size: 0.75rem;
    gap: 10px;
  }
}
</style>
