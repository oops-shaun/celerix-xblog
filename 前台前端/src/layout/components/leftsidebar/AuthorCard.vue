<script setup lang="ts">
import { onMounted } from 'vue'
import { LogoGithub } from '@vicons/ionicons5'
import { NIcon, NNumberAnimation } from 'naive-ui'
import { useThemeStore } from '@/stores/modules/theme'
import { useSiteStore } from '@/stores/modules/site' // 引入共享 Store

const themeStore = useThemeStore()
const siteStore = useSiteStore() // 实例化 Store

onMounted(() => {
  // 触发获取动作，Store 内部会拦截多余请求
  siteStore.fetchSiteInfo()
})
</script>

<template>
  <n-card class="widget-card" :bordered="false" hoverable>
    <n-flex vertical align="center" :size="16">

      <n-avatar
          round
          :size="100"
          :src="siteStore.siteInfo.siteLogo || 'https://oss.example.com/assets/sample.jpg'"
          class="avatar"
      />

      <n-flex vertical align="center" :size="4">
        <n-text strong style="font-size: 22px">{{ siteStore.siteInfo.authorName || 'CeleriX' }}</n-text>
        <n-gradient-text
            :gradient="{ deg: 180, from: 'rgb(85, 85, 85)', to: 'rgb(170, 170, 170)' }"
        >
          {{ siteStore.siteInfo.authorIntro || 'Stay hungry, stay foolish.' }}
        </n-gradient-text>
      </n-flex>

      <n-flex justify="space-around" style="width: 100%; padding: 10px 0;">
        <RouterLink to="/" class="stat-link">
          <div class="stat-item">
            <span class="stat-name">文章</span>
            <span class="stat-count"><n-number-animation :from="0" :to="siteStore.siteInfo.articleCount || 0" /></span>
          </div>
        </RouterLink>
        <RouterLink to="/tags" class="stat-link">
          <div class="stat-item">
            <span class="stat-name">标签</span>
            <span class="stat-count"><n-number-animation :from="0" :to="siteStore.siteInfo.tagCount || 0" /></span>
          </div>
        </RouterLink>
        <RouterLink to="/categories" class="stat-link">
          <div class="stat-item">
            <span class="stat-name">分类</span>
            <span class="stat-count"><n-number-animation :from="0" :to="siteStore.siteInfo.categoryCount || 0" /></span>
          </div>
        </RouterLink>
      </n-flex>

      <n-button
          tag="a"
          :href="siteStore.siteInfo.githubUrl || 'https://github.com'"
          target="_blank"
          block
          type="primary"
          secondary
          round
      >
        <template #icon>
          <n-icon><LogoGithub /></n-icon>
        </template>
        Follow Me
      </n-button>

    </n-flex>
  </n-card>
</template>

<style scoped>
/* 你的原版样式完全不动 */
.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}
.avatar {
  border: 2px solid var(--n-border-color);
  transition: transform 0.5s cubic-bezier(0.4, 0, 0.2, 1);
}
.avatar:hover {
  transform: rotate(360deg);
}
.stat-link {
  text-decoration: none;
  color: inherit;
}
.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  transition: transform 0.3s;
}
.stat-name {
  font-size: 14px;
  color: var(--n-text-color-3);
  margin-bottom: 4px;
  transition: color 0.3s;
}
.stat-count {
  font-size: 20px;
  font-weight: bold;
  color: var(--n-text-color);
  transition: color 0.3s;
}

.stat-item:hover {
  transform: translateY(-2px);
}
.stat-item:hover .stat-count,
.stat-item:hover .stat-name {
  color: v-bind('themeStore.primaryColor') !important;
}

@media (max-width: 480px) {
  .avatar {
    width: 80px !important;
    height: 80px !important;
  }
  .stat-name {
    font-size: 12px;
  }
  .stat-count {
    font-size: 17px;
  }
}
</style>