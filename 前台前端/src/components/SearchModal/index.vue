<template>
  <n-modal
      v-model:show="isVisible"
      class="search-modal"
      preset="card"
      :bordered="false"
      size="small"
      :style="{ width: '600px', maxWidth: '90vw', borderRadius: '12px' }"
      :on-after-leave="handleClose"
      autofocus
  >
    <template #header>
      <n-input
          v-model:value="keyword"
          placeholder="搜索文章标题或内容..."
          size="large"
          clearable
          :bordered="false"
          class="search-input"
          @input="handleInput"
      >
        <template #prefix>
          <n-icon :component="SearchOutline" size="20" color="var(--n-text-color-3)" />
        </template>
      </n-input>
    </template>

    <div class="search-result-container">
      <n-spin :show="loading">
        <n-scrollbar style="max-height: 50vh;">
          <template v-if="results.length > 0">
            <div
                v-for="item in results"
                :key="item.id"
                class="result-item"
                @click="goToArticle(item.id)"
            >
              <div class="result-title" v-html="item.title"></div>

              <div class="result-meta" v-if="item.categoryName || (item.tags && item.tags.length)">
                <span class="meta-item category" v-if="item.categoryName">
                  <n-icon :component="FolderOpenOutline" />
                  {{ item.categoryName }}
                </span>
                <template v-if="item.tags && item.tags.length">
                  <span class="meta-item tag" v-for="tag in item.tags" :key="tag.id">
                    <n-icon :component="PricetagOutline" />
                    {{ tag }}
                  </span>
                </template>
              </div>

              <div class="result-summary" v-html="item.summary"></div>
            </div>
          </template>

          <n-empty
              v-else-if="keyword && !loading"
              description="没有找到相关文章"
              class="empty-state"
          />

          <div v-else-if="!keyword" class="initial-state">
            输入关键字开始全局检索
          </div>
        </n-scrollbar>
      </n-spin>
    </div>
  </n-modal>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
// 【修改】：补充引入分类和标签对应的图标
import { SearchOutline, FolderOpenOutline, PricetagOutline } from '@vicons/ionicons5'
import request from '@/api/request'
import { useThemeStore } from '@/stores/modules/theme'
import type { Result } from '@/types/api'
import type { PageVo, Article } from '@/types/entity'

const router = useRouter()
const themeStore = useThemeStore()

// --- 状态定义 ---
const isVisible = ref(false)
const keyword = ref('')
const loading = ref(false)
const results = ref<Article[]>([])
let debounceTimer: ReturnType<typeof setTimeout> | null = null

// --- 核心方法 ---

// 暴露 open 方法供外部组件调用
const open = () => {
  isVisible.value = true
}
defineExpose({ open })

// 远程拉取搜索结果
const fetchSearch = async (val: string) => {
  if (!val.trim()) {
    results.value = []
    return
  }

  loading.value = true
  try {
    const res = await request.get<any, Result<PageVo<Article>>>('/article/search', {
      params: { keyword: val, pageNum: 1, pageSize: 10 }
    })
    results.value = res.data.rows
  } catch (error) {
    console.error('Search Modal Fetch Error:', error)
  } finally {
    loading.value = false
  }
}

// 监听输入并防抖 (300ms)
const handleInput = (val: string) => {
  if (debounceTimer) clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => fetchSearch(val), 300)
}

// 路由跳转
const goToArticle = (id: number) => {
  isVisible.value = false
  // 将搜索关键字通过 query 参数透传给详情页
  router.push({ path: `/article/${id}`, query: { keyword: keyword.value } })
}

// 弹窗关闭后状态重置，避免下次打开有残影
const handleClose = () => {
  keyword.value = ''
  results.value = []
  if (debounceTimer) clearTimeout(debounceTimer)
}
</script>

<style scoped>
/* 深度干预输入框样式，去掉边框使其类似 Spotlight */
.search-input :deep(.n-input__border),
.search-input :deep(.n-input__state-border) {
  display: none;
}
.search-input :deep(input) {
  font-size: 16px;
}

.search-result-container {
  min-height: 120px;
  padding: 0 4px;
}

/* 结果项列表容器 */
.result-item {
  padding: 12px 16px;
  margin-bottom: 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
}

/* Hover 时利用 NaiveUI 原生 CSS 变量实现自适应暗色/亮色的高亮 */
.result-item:hover {
  background-color: var(--n-border-color);
}

/* 微调标题底部间距，为下方的标签留出呼吸感 */
.result-title {
  font-size: 16px;
  font-weight: 500;
  color: var(--n-text-color);
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* ================= 【新增】：分类与标签样式 ================= */
.result-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 6px;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--n-text-color-3);
  background-color: rgba(136, 136, 136, 0.08);
  padding: 2px 6px;
  border-radius: 4px;
  transition: color 0.3s, background-color 0.3s;
}

.meta-item.category {
  color: v-bind('themeStore.primaryColor');
  background-color: color-mix(in srgb, v-bind('themeStore.primaryColor') 10%, transparent);
}

.result-item:hover .meta-item.tag {
  color: v-bind('themeStore.primaryColor');
}
/* ========================================================== */

.result-summary {
  font-size: 13px;
  color: var(--n-text-color-3);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  line-height: 1.5;
}

/* ★ 关键：利用深度选择器 + v-bind 捕获并高亮 Elasticsearch 吐出的 <em> 标签 */
:deep(em) {
  color: v-bind('themeStore.primaryColor');
  font-style: normal;
  font-weight: 600;
  /* 利用 color-mix 混合 20% 的主题色和透明色，完美兼容明暗主题，无需写死 rgba */
  background-color: color-mix(in srgb, v-bind('themeStore.primaryColor') 20%, transparent);
  padding: 0 4px;
  border-radius: 4px;
  transition: all 0.3s;
}

/* 空状态与初始提示占位 */
.empty-state, .initial-state {
  padding: 40px 0;
  text-align: center;
  color: var(--n-text-color-3);
}

@media (max-width: 640px) {
  .search-input :deep(input) {
    font-size: 14px;
  }
  .result-item {
    padding: 10px 12px;
  }
  .result-title {
    font-size: 14px;
    white-space: normal;
  }
  .result-summary {
    font-size: 12px;
  }
  .search-result-container {
    padding: 0 2px;
  }
}
</style>