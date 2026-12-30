<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { FlameOutline, EyeOutline } from '@vicons/ionicons5'
import { NIcon } from 'naive-ui'
import { getHotArticleListApi } from '@/api/article'
import { useSiteStore } from '@/stores/modules/site'

const siteStore = useSiteStore()

const router = useRouter()
const route = useRoute()
const hotList = ref<any[]>([])
const loading = ref(false)

const fetchHotArticles = async () => {
  loading.value = true
  try {
    const res = await getHotArticleListApi()
    hotList.value = res.data || []
  } catch (error) {
    console.error('获取热门文章失败', error)
  } finally {
    loading.value = false
  }
}

onMounted(fetchHotArticles)
watch(() => route.fullPath, fetchHotArticles)

const goToDetail = (id: number) => router.push(`/Article/${id}`)
</script>

<template>
  <n-card class="widget-card" :bordered="false" hoverable>
    <template #header>
      <div class="card-header-title">
        <n-icon color="#e45649" size="20"><FlameOutline /></n-icon>
        <span>热门文章</span>
      </div>
    </template>

    <n-spin :show="loading" size="small">
      <n-list hoverable clickable class="hot-list">
        <n-list-item
            v-for="(item, index) in hotList"
            :key="item.id"
            @click="goToDetail(item.id)"
            class="hot-list-item"
        >
          <div class="hot-item-content">
            <div class="thumbnail-wrapper">
              <img :src="item.thumbnail || siteStore.defaultCover" alt="cover" />
            </div>
            <div class="article-info">
              <div class="hot-title" :title="item.title">{{ item.title }}</div>
              <div class="hot-views">
                <n-icon><EyeOutline /></n-icon>
                {{ item.viewCount || 0 }} 阅读
              </div>
            </div>
          </div>
        </n-list-item>
        <n-empty v-if="!loading && hotList.length === 0" description="暂无热门文章" />
      </n-list>
    </n-spin>
  </n-card>
</template>

<style scoped>
.widget-card { border-radius: 12px; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04); }
.hot-list { --n-color-hover: transparent; }
.hot-list-item { padding: 10px 4px !important; }
:deep(.n-list-item__main) { min-width: 0; overflow: hidden; flex: 1; }

.hot-item-content { display: flex; align-items: center; gap: 12px; width: 100%; overflow: hidden; }
.thumbnail-wrapper { width: 44px; height: 44px; border-radius: 6px; overflow: hidden; flex-shrink: 0; }
.thumbnail-wrapper img { width: 100%; height: 100%; object-fit: cover; }
.article-info { flex: 1; min-width: 0; display: flex; flex-direction: column; justify-content: center; }

.hot-title {
  font-size: 13px;
  color: var(--n-text-color);
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.3s;
}
.n-list-item:hover .hot-title { color: #18a058; }

.hot-views {
  font-size: 11px;
  color: #999;
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 6px;
  line-height: 1;
}
.hot-views .n-icon { display: flex; align-items: center; }

/* 【公共图标居中样式】 */
.card-header-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 16px;
  font-weight: bold;
  line-height: 1;
}
.card-header-title .n-icon { display: flex; align-items: center; }

@media (max-width: 480px) {
  .card-header-title {
    font-size: 14px;
  }
  .hot-title {
    font-size: 12px;
    white-space: normal;
  }
}
</style>