<template>
  <div class="error-page">
    <n-card class="widget-card error-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false">
      <n-result
          status="404"
          title="404 找不到北了"
          description="哎呀，这个页面似乎掉进了次元裂缝，或者被博主悄悄删掉了..."
          size="huge"
      >
        <template #icon>
          <div class="error-icon-wrapper">
            <!-- 使用电波或迷路相关的图标 -->
            <n-icon size="150" :color="themeStore.primaryColor">
              <PlanetOutline />
            </n-icon>
          </div>
        </template>
        <template #footer>
          <n-space justify="center" :size="20">
            <n-button
                type="primary"
                secondary
                round
                strong
                @click="goBack"
            >
              返回上一页
            </n-button>
            <n-button
                type="primary"
                round
                strong
                @click="goHome"
            >
              带我回家
            </n-button>
          </n-space>
        </template>
      </n-result>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { PlanetOutline } from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'

const router = useRouter()
const themeStore = useThemeStore()

const goBack = () => router.back()
const goHome = () => router.push('/')
</script>

<style scoped>
.error-page {
  width: 100%;
  min-height: 70vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
}

.error-card {
  max-width: 700px;
  width: 100%;
  border-radius: 16px;
  padding: 60px 40px;
  /* 复用全局卡片阴影规范 */
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.05);
  text-align: center;
}

.error-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.error-icon-wrapper {
  margin-bottom: 20px;
  /* 增加一个漂浮动画，增加灵动感 */
  animation: float 3s ease-in-out infinite;
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-15px); }
}

/* 进场动画：参考你之前的 Placeholder 组件 */
:deep(.n-result) {
  animation: slideUp 0.8s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(40px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 适配移动端 */
@media (max-width: 600px) {
  .error-card {
    padding: 40px 20px;
  }
}
</style>