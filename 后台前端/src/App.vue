<template>
  <n-config-provider
      :theme="themeStore.activeTheme"
      :theme-overrides="themeStore.themeOverrides"
  >
    <n-global-style />
    <n-loading-bar-provider>
      <n-dialog-provider>
        <n-message-provider>
          <router-view v-slot="{ Component }">
            <transition name="fade-slide" mode="out-in">
              <component :is="Component" />
            </transition>
          </router-view>
        </n-message-provider>
      </n-dialog-provider>
    </n-loading-bar-provider>
  </n-config-provider>
</template>

<script setup lang="ts">
import { useThemeStore } from '@/stores/modules/theme'
import { watchEffect } from 'vue'

const themeStore = useThemeStore()

// 监听主题变化，动态同步 html 根节点的 dark 类名
watchEffect(() => {
  const root = document.documentElement
  if (themeStore.isDark) {
    root.classList.add('dark')
  } else {
    root.classList.remove('dark')
  }
})
</script>

<style>
/* ================== 全局滚动条主题化 ================== */
::-webkit-scrollbar { width: 8px; height: 8px; }
::-webkit-scrollbar-track { background: transparent; }
::-webkit-scrollbar-thumb {
  background-color: v-bind('themeStore.primaryColor + "80"');
  border-radius: 10px;
  transition: background-color 0.3s ease;
}
::-webkit-scrollbar-thumb:hover { background-color: v-bind('themeStore.primaryColor'); }

/* 针对 Firefox 浏览器 */
* {
  scrollbar-width: thin;
  scrollbar-color: v-bind('themeStore.primaryColor') transparent;
}

body {
  margin: 0; padding: 0;
  font-family: v-bind('themeStore.themeOverrides.common?.fontFamily || "inherit"');
  transition: background-color 0.4s cubic-bezier(0.4, 0, 0.2, 1), color 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

/* ================== 核心动画系统 (View Transitions) ================== */

::view-transition-old(root),
::view-transition-new(root) {
  animation: none;
  mix-blend-mode: normal;
}

/* 默认（切回明亮模式时）：旧视图在上层，执行收缩动画 */
::view-transition-old(root) {
  z-index: 9999;
}
::view-transition-new(root) {
  z-index: 1;
}

/* 处于暗黑模式（切向暗黑模式时）：新视图在上层，执行扩散动画 */
html.dark::view-transition-old(root) {
  z-index: 1;
}
html.dark::view-transition-new(root) {
  z-index: 9999;
}

/* 切换期间强行屏蔽所有 CSS 渐变，防止快照拍错 */
.disable-transition,
.disable-transition * {
  transition: none !important;
}




/* 路由过渡动画 */
.fade-slide-enter-active, .fade-slide-leave-active {
  transition: opacity 0.3s, transform 0.3s;
}
.fade-slide-enter-from { opacity: 0; transform: translateX(-15px); }
.fade-slide-leave-to { opacity: 0; transform: translateX(15px); }
</style>