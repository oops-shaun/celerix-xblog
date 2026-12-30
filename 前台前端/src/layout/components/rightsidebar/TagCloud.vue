<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { PricetagOutline } from '@vicons/ionicons5'
import { NIcon } from 'naive-ui'
import { getAllTagNamesApi } from '@/api/tag'

const router = useRouter()
const tags = ref<any[]>([])
const loading = ref(false)

const types = ['success', 'warning', 'error', 'info', 'primary'] as const
const getRandomType = () => types[Math.floor(Math.random() * types.length)]

onMounted(async () => {
  loading.value = true
  try {
    const res = await getAllTagNamesApi()
    tags.value = res.data || []
  } catch (error) {
    console.error('获取标签失败', error)
  } finally {
    loading.value = false
  }
})

const goToTag = (id: number, name: string) => {
  // 直接跳转到 /tag/1
  router.push({path: `/tag/${id}`, state: { name: name }}).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  })
}
</script>

<template>
  <n-card class="widget-card" :bordered="false" hoverable>
    <template #header>
      <div class="card-header-title">
        <n-icon color="#18a058" size="20"><PricetagOutline /></n-icon>
        <span>标签云</span>
      </div>
    </template>

    <n-spin :show="loading" size="small">
      <div class="tag-cloud">
        <n-tag
            v-for="tag in tags"
            :key="tag.id || tag.name"
            :type="getRandomType()"
            round
            class="tag-item"
            @click="goToTag(tag.id, tag.name)"
        >
          {{ tag.name }}
        </n-tag>
        <n-empty v-if="!loading && tags.length === 0" description="暂无标签" />
      </div>
    </n-spin>
  </n-card>
</template>

<style scoped>
.widget-card { border-radius: 12px; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04); }
.tag-cloud { display: flex; flex-wrap: wrap; gap: 10px; }
.tag-item { cursor: pointer; transition: transform 0.2s; }
.tag-item:hover { transform: scale(1.1); }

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
</style>