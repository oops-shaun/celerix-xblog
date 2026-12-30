<template>
  <div class="placeholder-page">
    <n-card class="widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false">
      <n-result
          status="404"
          title="该模块正在紧急施工中"
          description="博主正在疯狂敲代码，这个页面很快就会和你见面了！"
          size="huge"
      >
        <template #icon>
          <!-- 这里使用了一个代表施工的图标 -->
          <n-icon size="120" :color="themeStore.primaryColor">
            <HammerOutline />
          </n-icon>
        </template>
        <template #footer>
          <div class="footer-actions">
            <n-button
                type="primary"
                secondary
                round
                @click="goBack"
            >
              返回上一页
            </n-button>
            <n-button
                type="primary"
                round
                @click="goHome"
            >
              回到首页
            </n-button>
          </div>
        </template>
      </n-result>

      <!-- 增加一个有趣的动态进度条，象征正在开发 -->
      <div class="dev-progress">
        <div class="progress-label">当前开发进度</div>
        <n-progress
            type="line"
            :percentage="78"
            :indicator-placement="'inside'"
            processing
            :color="themeStore.primaryColor"
            :height="24"
            border-radius="12px"
        />
      </div>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { HammerOutline } from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'

const router = useRouter()
const themeStore = useThemeStore()

const goBack = () => router.back()
const goHome = () => router.push('/')
</script>

<style scoped>
.placeholder-page {
  width: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
}

.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  padding: 40px;
  max-width: 800px;
  width: 100%;
}

.widget-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.footer-actions {
  display: flex;
  justify-content: center;
  gap: 16px;
  margin-top: 20px;
}

.dev-progress {
  margin-top: 60px;
  max-width: 500px;
  margin-left: auto;
  margin-right: auto;
}

.progress-label {
  text-align: center;
  margin-bottom: 12px;
  font-weight: bold;
  color: var(--n-text-color-3);
}

/* 进场动画 */
:deep(.n-result) {
  animation: slideUp 0.8s ease;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(30px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>