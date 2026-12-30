<template>
  <n-card class="widget-card" :bordered="false" hoverable>
    <!-- Header 部分：为 n-icon 增加抖动类名 -->
    <template #header>
      <div class="card-header-title">
        <n-icon color="#FD1D1D" size="20" class="announcement-shake">
          <BalloonSharp/>
        </n-icon>
        <span>公告</span>
      </div>
    </template>

    <n-text depth="2" class="announcement-content">
      欢迎大家来到我的博客~
    </n-text>
  </n-card>
</template>

<script setup lang="ts">
import { BalloonSharp } from '@vicons/ionicons5'
import { NIcon } from 'naive-ui'
</script>

<style scoped>
.widget-card {
  border-radius: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  transition: all 0.3s ease;
}

/* 遵循规范：图标与文字居中对齐 */
.card-header-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 16px;
  font-weight: bold;
  line-height: 1;
}

.card-header-title .n-icon {
  display: flex;
  align-items: center;
}

.announcement-content {
  line-height: 1.6;
  font-size: 14px;
  display: block;
  /* 确保长文字时也能优雅展示 */
  word-break: break-all;
}

/*
 * 间歇性抖动动画
 * 总时长 3s：前 0.5s 快速抖动，后 2.5s 保持静止
 */
.announcement-shake {
  animation: shake-animation 3s infinite;
  /* 确保旋转中心在图标底部或中心，看起来更自然 */
  transform-origin: center bottom;
}

@keyframes shake-animation {
  0% { transform: rotate(0); }
  2% { transform: rotate(-10deg); }
  4% { transform: rotate(10deg); }
  6% { transform: rotate(-10deg); }
  8% { transform: rotate(10deg); }
  10% { transform: rotate(-10deg); }
  12% { transform: rotate(10deg); }
  14% { transform: rotate(0); }
  100% { transform: rotate(0); }
}

/* 当用户 Hover 卡片时，可以适当缩放图标增强交互感 */
.widget-card:hover .announcement-shake {
  animation-play-state: paused; /* 悬停时停止抖动，让用户看清 */
  transform: scale(1.1);
  transition: transform 0.3s ease;
}

@media (max-width: 480px) {
  .card-header-title {
    font-size: 14px;
  }
  .announcement-content {
    font-size: 13px;
  }
}
</style>