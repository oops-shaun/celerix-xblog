<script setup lang="ts">
import { computed, onMounted } from 'vue'
import {
  InformationCircleOutline,
  TimeOutline,
  PulseOutline,
  AnalyticsOutline
} from '@vicons/ionicons5'
import { NIcon, NNumberAnimation } from 'naive-ui'
import { useSiteStore } from '@/stores/modules/site' // 引入共享 Store

const siteStore = useSiteStore() // 实例化 Store

// 简单格式化后端传来的 Date 字符串
const formattedUpdateTime = computed(() => {
  if (!siteStore.siteInfo.lastUpdateTime) return '获取中...'
  return siteStore.siteInfo.lastUpdateTime.split('T')[0]
})

const formatTimeAgo = (dateStr?: string) => {
  if (!dateStr) return '未知'
  const date = new Date(dateStr).getTime()
  const now = Date.now()
  const diff = Math.floor((now - date) / 1000)

  if (diff < 60) return '刚刚'
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`
  if (diff < 604800) return `${Math.floor(diff / 86400)} 天前`
  if (diff < 2592000) return `${Math.floor(diff / 604800)} 周前`
  if (diff < 31104000) return `${Math.floor(diff / 2592000)} 个月前`
  return `${Math.floor(diff / 31104000)} 年前`
}

onMounted(() => {
  // 触发获取动作，Store 会复用已有的数据或正在进行的请求
  siteStore.fetchSiteInfo()
})
</script>

<template>
  <n-card class="widget-card" :bordered="false" hoverable>
    <template #header>
      <div class="card-header-title">
        <n-icon color="#2080f0" size="20"><InformationCircleOutline /></n-icon>
        <span>网站信息</span>
      </div>
    </template>

    <div class="info-list">
      <div class="info-item">
        <span class="info-label"><n-icon size="16"><PulseOutline /></n-icon>运行时间</span>
        <span class="info-value"><n-number-animation locale="ru-RU" :from="0" :to="siteStore.siteInfo.runningDays || 0" /> 天</span>
      </div>
      <div class="info-item">
        <span class="info-label"><n-icon size="16"><AnalyticsOutline /></n-icon>总访问量</span>
        <span class="info-value"><n-number-animation locale="ru-RU" :from="0" :to="siteStore.siteInfo.totalViews || 0" /> 次</span>
      </div>
      <div class="info-item">
        <span class="info-label"><n-icon size="16"><TimeOutline /></n-icon>最后更新</span>
        <span class="info-value" style="font-size: 13px;">{{ formatTimeAgo(formattedUpdateTime) }}</span>
      </div>
    </div>
  </n-card>
</template>

<style scoped>
/* 你的原版样式完全不动 */
.widget-card { border-radius: 12px; box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04); }
.info-list { display: flex; flex-direction: column; gap: 12px; }
.info-item { display: flex; justify-content: space-between; align-items: center; font-size: 14px; }
.info-label {
  color: #666; display: flex; align-items: center; gap: 6px; line-height: 1;
}
.info-label .n-icon { display: flex; align-items: center; }
.info-value { font-weight: bold; color: var(--n-text-color); }
.card-header-title {
  display: flex; align-items: center; gap: 6px; font-size: 16px; font-weight: bold; line-height: 1;
}
.card-header-title .n-icon { display: flex; align-items: center; }

@media (max-width: 480px) {
  .info-item {
    font-size: 13px;
  }
  .card-header-title {
    font-size: 14px;
  }
}
</style>