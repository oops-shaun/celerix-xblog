<template>
  <n-layout
      class="app-wrapper"
      :class="{ 'is-dark': themeStore.isDark }"
      position="absolute"
  >
    <n-layout
        ref="layoutInstRef"
        position="absolute"
        style="top: 0; bottom: 0;"
        :native-scrollbar="true"
        @scroll="handleScroll"
        class="main-content-layout"
    >
      <Header
          :manual-hidden="isHeaderHidden"
          style="position: sticky; top: 0; z-index: 1000;"
      />

      <main class="app-main">
        <aside class="left-sidebar" v-if="leftComponents.length > 0">
          <component v-for="compName in leftNormal" :key="compName" :is="componentMap[compName]" />
          <div class="sticky-wrapper" :class="{ 'stick-to-top': isHeaderHidden }" v-if="leftSticky.length > 0">
            <component v-for="compName in leftSticky" :key="compName" :is="componentMap[compName]" />
          </div>
        </aside>

        <section class="content-area">
          <router-view v-slot="{ Component, route }">
            <transition name="fade-slide" mode="out-in" @after-leave="resetScroll">
              <component :is="Component" :key="route.fullPath" />
            </transition>
          </router-view>
        </section>

        <aside class="right-sidebar" v-if="rightComponents.length > 0">
          <component v-for="compName in rightNormal" :key="compName" :is="componentMap[compName]" />
          <div class="sticky-wrapper" :class="{ 'stick-to-top': isHeaderHidden }" v-if="rightSticky.length > 0">
            <component v-for="compName in rightSticky" :key="compName" :is="componentMap[compName]" />
          </div>
        </aside>
      </main>
      <Footer />
    </n-layout>

    <BackToTop :show="showBackTop" :progress="scrollProgress" @scrollToTop="scrollToTop" />
  </n-layout>
</template>

<script setup lang="ts">
import BackToTop from './components/extra/BackToTop.vue';
import { computed, ref } from 'vue';
import { useRoute } from 'vue-router';
import { useThemeStore } from '@/stores/modules/theme';
import Header from './components/header/index.vue';
import Footer from './components/footer/index.vue';
import AuthorCard from './components/leftsidebar/AuthorCard.vue';
import Announcement from './components/leftsidebar/Announcement.vue';
import TagCloud from './components/rightsidebar/TagCloud.vue';
import TableOfContents from './components/leftsidebar/TableOfContents.vue';
import HotArticles from './components/rightsidebar/HotArticles.vue';
import WebInfo from './components/rightsidebar/WebInfo.vue';

const route = useRoute();
const themeStore = useThemeStore();

const showBackTop = ref(false);
const scrollProgress = ref(0);
const layoutInstRef = ref<any>(null);

const componentMap: Record<string, any> = {
  AuthorCard, Announcement, TagCloud, TableOfContents, HotArticles, WebInfo
};

const nonStickyList = ['AuthorCard', 'Announcement'];
const leftComponents = computed(() => (route.meta.leftSidebar as string[]) || []);
const leftNormal = computed(() => leftComponents.value.filter(c => nonStickyList.includes(c)));
const leftSticky = computed(() => leftComponents.value.filter(c => !nonStickyList.includes(c)));

const rightComponents = computed(() => (route.meta.rightSidebar as string[]) || []);
const rightNormal = computed(() => rightComponents.value.filter(c => nonStickyList.includes(c)));
const rightSticky = computed(() => rightComponents.value.filter(c => !nonStickyList.includes(c)));

const isHeaderHidden = ref(false);
let lastScrollY = 0;

const resetScroll = () => {
  if (layoutInstRef.value) {
    layoutInstRef.value.scrollTo({ top: 0, behavior: 'auto' });
  }
};

const handleScroll = (e: Event) => {
  const target = e.target as HTMLElement;
  if (!target) return;

  const currentScrollY = target.scrollTop;
  const scrollHeight = target.scrollHeight - target.clientHeight;

  showBackTop.value = currentScrollY > 300;
  scrollProgress.value = scrollHeight > 0 ? currentScrollY / scrollHeight : 0;

  if (currentScrollY > 80 && currentScrollY > lastScrollY) {
    isHeaderHidden.value = true;
  } else {
    isHeaderHidden.value = false;
  }
  lastScrollY = currentScrollY;
};

const scrollToTop = () => {
  if (layoutInstRef.value) {
    layoutInstRef.value.scrollTo({ top: 0, behavior: 'smooth' });
  }
};
</script>

<style scoped>
.app-wrapper {
  background-color: #f0f2f5;
  transition: background-color 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.app-wrapper.is-dark {
  background-color: #101014;
}

.layout-header {
  background-color: transparent;
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}

:deep(.widget-card) {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}
.app-wrapper.is-dark :deep(.widget-card) {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.app-main {
  flex: 1;
  display: flex;
  justify-content: space-between;
  align-items: stretch;
  max-width: 1650px;
  margin: 0 auto;
  padding: 20px 20px 40px;
  width: 100%;
  gap: 24px;
  box-sizing: border-box;
}

.left-sidebar, .right-sidebar {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.sticky-wrapper {
  position: sticky;
  top: 84px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  height: fit-content;
  transition: top 0.4s cubic-bezier(0.4, 0, 0.2, 1);
}
.sticky-wrapper.stick-to-top {
  top: 20px;
}

.content-area {
  flex: 1;
  min-width: 0;
  min-height: 80vh;
}

.fade-slide-enter-active, .fade-slide-leave-active {
  transition: opacity 0.3s ease, transform 0.3s ease;
}
.fade-slide-enter-from { opacity: 0; transform: translateY(15px); }
.fade-slide-leave-to { opacity: 0; transform: translateY(-15px); }

/* 🌟 核心修改：移动端布局顺延替换原来的 display: none */
@media (max-width: 1024px) {
  .app-main {
    flex-direction: column; /* 改为纵向排列 */
    padding: 16px 12px; /* 减小移动端边距 */
  }
  .content-area {
    order: 1; /* 内容区排在最前面 */
  }
  .left-sidebar {
    order: 2; /* 左侧栏排中间 */
    width: 100%;
  }
  .right-sidebar {
    order: 3; /* 右侧栏排最后 */
    width: 100%;
  }
  .sticky-wrapper {
    position: static; /* 取消手机端的粘性定位，随页面自然滚动 */
  }
}
</style>