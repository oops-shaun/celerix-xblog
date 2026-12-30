<template>
  <transition name="back-top-fade">
    <div
        v-if="show"
        class="back-to-top"
        :class="{ 'is-dark': themeStore.isDark }"
        @click="handleScrollToTop"
        aria-label="回到顶部"
    >
      <n-icon size="24">
        <ArrowUp />
      </n-icon>
      <svg class="progress-ring" viewBox="0 0 44 44">
        <circle
            class="progress-ring__circle"
            stroke-width="2"
            fill="transparent"
            r="20"
            cx="22"
            cy="22"
            :style="{ strokeDashoffset: progressOffset }"
        />
      </svg>
    </div>
  </transition>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { ArrowUp } from '@vicons/ionicons5';
import { useThemeStore } from '@/stores/modules/theme';

const props = defineProps<{
  show: boolean;
  progress: number;
}>();

const emit = defineEmits(['scrollToTop']);
const themeStore = useThemeStore();

const progressOffset = computed(() => {
  const circumference = 2 * Math.PI * 20;
  return circumference - props.progress * circumference;
});

const handleScrollToTop = () => {
  emit('scrollToTop');
};
</script>

<style scoped>
.back-to-top {
  position: fixed;
  right: 40px;
  bottom: 60px;
  width: 44px;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  cursor: pointer;
  z-index: 999;
  /* 使用变量控制背景和阴影，增加 transition 实现丝滑切换 */
  background: rgba(255, 255, 255, 0.85);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  color: v-bind('themeStore.primaryColor');
  backdrop-filter: blur(8px);
  -webkit-backdrop-filter: blur(8px);
  transition:
      transform 0.4s cubic-bezier(0.4, 0, 0.2, 1),
      opacity 0.4s,
      background-color 0.3s, /* 颜色切换过渡 */
      box-shadow 0.3s,
      color 0.3s;
}

/* 暗黑模式样式：显式绑定类名更可靠 */
.back-to-top.is-dark {
  background: rgba(45, 45, 50, 0.85);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.4);
}

.back-to-top:hover {
  transform: translateY(-5px);
  background: v-bind('themeStore.primaryColor');
  color: #fff !important;
}

.progress-ring {
  position: absolute;
  top: 0;
  left: 0;
  transform: rotate(-90deg);
  pointer-events: none;
}

.progress-ring__circle {
  transition: stroke-dashoffset 0.1s, stroke 0.3s;
  stroke: v-bind('themeStore.primaryColor');
  stroke-linecap: round;
  stroke-dasharray: 125.66;
}

.back-to-top:hover .progress-ring__circle {
  stroke: rgba(255, 255, 255, 0.4);
}

/* 进场/离场动画 */
.back-top-fade-enter-from,
.back-top-fade-leave-to {
  opacity: 0;
  transform: scale(0.5) rotate(180deg);
}

@media (max-width: 768px) {
  .back-to-top {
    right: 20px;
    bottom: 30px;
  }
}

@media (max-width: 480px) {
  .back-to-top {
    right: 12px;
    bottom: 20px;
    width: 38px;
    height: 38px;
  }
  .back-to-top .n-icon {
    font-size: 20px;
  }
  .progress-ring {
    width: 38px;
    height: 38px;
  }
}
</style>