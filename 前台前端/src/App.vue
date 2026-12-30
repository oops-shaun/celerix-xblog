<template>
  <n-config-provider
      :theme="themeStore.activeTheme"
      :theme-overrides="themeStore.themeOverrides"
  >
    <n-global-style />
    <n-loading-bar-provider>
      <n-dialog-provider>
        <n-message-provider>

          <GlobalApi />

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
import { useSiteStore } from '@/stores/modules/site'
import { watchEffect, watch, onMounted, onUnmounted, computed } from 'vue'
import { useHead } from '@vueuse/head'
import GlobalApi from '@/components/GlobalApi.vue'

const themeStore = useThemeStore()
const siteStore = useSiteStore()

// 监听主题变化，动态同步 html 根节点的 dark 类名
watchEffect(() => {
  const root = document.documentElement
  if (themeStore.isDark) {
    root.classList.add('dark')
  } else {
    root.classList.remove('dark')
  }
})

// ================== 新增：全局复制拦截与版权追加 ==================
const handleCopy = (e: ClipboardEvent) => {
  // 获取当前用户选中的文本
  const selection = window.getSelection();
  const selectedText = selection?.toString() || '';

  // 【体验优化】：只有复制内容超过 50 个字符时，才追加版权信息。
  // 避免用户只是复制一个单词或一句极短的代码时被版权后缀刷屏
  if (selectedText.length < 50) {
    return;
  }

  // 阻止浏览器的默认复制行为，由我们来接管剪贴板
  e.preventDefault();

  // 动态获取当前所在页面的完整 URL
  const currentUrl = window.location.href;

  const siteName = siteStore.siteInfo.siteName || "个人博客"
  const authorName = siteStore.siteInfo.authorName || "CeleriX"

  const copyrightText = `\n\n------------------------------------------------\n作者：${authorName}\n链接：${currentUrl}\n来源：${siteName}\n版权声明：本博客所有文章除特别声明外，均采用 CC BY-NC-SA 4.0 许可协议。转载请保留此段声明！`;

  // 将拼接后的文本写入剪贴板
  if (e.clipboardData) {
    e.clipboardData.setData('text/plain', selectedText + copyrightText);
  }

  // 🌟 使用我们之前巧妙挂载在全局 window 上的 Message API 弹出绝美提示
  if ((window as any).$message) {
    (window as any).$message.success('复制成功，转载请保留版权信息 💖');
  }
};

// ================== 全局 SEO 元标签（站点级默认值） ==================
useHead(computed(() => {
  const s = siteStore.siteInfo
  return {
    title: s.siteName || '个人博客',
    meta: [
      { name: 'description', content: s.siteDescription || '' },
      { name: 'keywords', content: s.siteKeywords || '' },
      { name: 'author', content: s.authorName || '' },
      { property: 'og:site_name', content: s.siteName || '个人博客' },
      { property: 'og:image', content: s.siteLogo || '' },
    ],
  }
}))

// 在 App 挂载时，给整个文档绑定 copy 事件
onMounted(() => {
  siteStore.fetchSiteInfo();
  document.addEventListener('copy', handleCopy);

  // 动态更新 Favicon
  watch(() => siteStore.siteInfo.siteFavicon, (faviconUrl) => {
    const link = document.getElementById('dynamic-favicon') as HTMLLinkElement | null;
    if (link && faviconUrl) {
      link.href = faviconUrl;
    }
  }, { immediate: true });
});

// 在 App 卸载时清理事件，防止内存泄漏（虽然 App 组件一般不会被卸载，但这是良好的代码习惯）
onUnmounted(() => {
  document.removeEventListener('copy', handleCopy);
});
</script>

<style>
/* ================== 全局滚动条主题化 ================== */

/* 针对 Webkit 浏览器 (Chrome, Edge, Safari) */
::-webkit-scrollbar {
  width: 8px;
  height: 8px;
}

::-webkit-scrollbar-track {
  background: transparent;
}

::-webkit-scrollbar-thumb {
  /* 初始状态：绑定主题色并设置 50% 透明度 */
  background-color: v-bind('themeStore.primaryColor + "80"');
  border-radius: 10px;
  transition: background-color 0.3s ease;
}

::-webkit-scrollbar-thumb:hover {
  /* 悬浮状态：切换为 100% 不透明的主题色 */
  background-color: v-bind('themeStore.primaryColor');
}

/* 针对 Firefox 浏览器 */
* {
  scrollbar-width: thin;
  scrollbar-color: v-bind('themeStore.primaryColor') transparent;
}

/* ================== 基础样式与过渡 ================== */
body {
  margin: 0;
  padding: 0;
  font-family: v-bind('themeStore.themeOverrides.common?.fontFamily || "inherit"');
  transition: background-color 0.4s cubic-bezier(0.4, 0, 0.2, 1),
  color 0.4s cubic-bezier(0.4, 0, 0.2, 1);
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

/* 路由切换动画 */
.fade-slide-enter-active,
.fade-slide-leave-active {
  transition: all 0.3s ease;
}

.fade-slide-enter-from {
  opacity: 0;
  transform: translateX(-20px);
}

.fade-slide-leave-to {
  opacity: 0;
  transform: translateX(20px);
}
</style>