<template>
  <div class="tag-page">
    <!-- ================= 顶部路径卡片 ================= -->
    <n-card class="path-card widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" hoverable>
      <div class="path-content">
        <n-icon :color="themeStore.primaryColor" size="22"><PricetagOutline /></n-icon>
        <span class="path-text">
          <span class="highlight">标签云</span>
        </span>
      </div>
    </n-card>

    <!-- ================= 标签云卡片 ================= -->
    <n-card class="widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" hoverable style="margin-top: 24px;">
      <n-spin :show="loading">
        <div class="tag-cloud-container">
          <n-tag
              v-for="(tag, index) in tagList"
              :key="tag.id || tag.name"
              :type="getRandomType(index)"
              size="large"
              round
              class="tag-item hoverable-tag"
              @click="goToTag(tag.id, tag.name)"
          >
            {{ tag.name }}
          </n-tag>
        </div>
        <n-empty v-if="!loading && tagList.length === 0" description="暂无标签" class="empty-state" />
      </n-spin>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { PricetagOutline } from '@vicons/ionicons5'
import { getAllTagNamesApi } from '@/api/tag'
import { useThemeStore } from '@/stores/modules/theme'

const router = useRouter()
const themeStore = useThemeStore()
const loading = ref(true)
const tagList = ref<any[]>([])

const types = ['success', 'warning', 'error', 'info', 'primary'] as const
const getRandomType = (index: number) => types[index % types.length]

const fetchTags = async () => {
  loading.value = true
  try {
    const res = await getAllTagNamesApi()
    if (res.code === 200) {
      tagList.value = res.data || []
    }
  } catch (error) {
    console.error('获取标签列表失败:', error)
  } finally {
    loading.value = false
  }
}

const goToTag = (id: number, name: string) => {
  router.push({
    path: `/tag/${id}`, // 路径上只暴露 ID
    state: { name: name } // 名字藏在 state 里带给目标页
  }).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  })
}

onMounted(() => fetchTags())
</script>

<style scoped>
.tag-page { width: 100%; display: flex; flex-direction: column; }

/* 路径卡片 */
.widget-card { border-radius: 12px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04); }
.widget-card.is-dark { box-shadow: none; border: 1px solid var(--n-border-color); }
.path-card { padding: 8px 4px; }
.path-content { display: flex; align-items: center; gap: 12px; font-size: 1.1rem; font-weight: bold; }
.path-text { color: var(--n-text-color-3); display: flex; align-items: center; gap: 10px; }
.highlight { color: v-bind('themeStore.primaryColor'); font-size: 1.2rem; }

/* 标签云容器 */
.tag-cloud-container {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  justify-content: center;
  padding: 20px 10px;
}

.hoverable-tag {
  cursor: pointer;
  padding: 8px 16px;
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1), box-shadow 0.3s;
}

.hoverable-tag:hover {
  transform: translateY(-4px) scale(1.05);
  box-shadow: 0 6px 12px rgba(0, 0, 0, 0.1);
}

.empty-state { margin: 60px 0; }

@media (max-width: 480px) {
  .tag-cloud-container {
    gap: 12px;
    padding: 16px 6px;
  }
  .path-content {
    font-size: 1rem;
  }
  .highlight {
    font-size: 1.1rem;
  }
}
</style>