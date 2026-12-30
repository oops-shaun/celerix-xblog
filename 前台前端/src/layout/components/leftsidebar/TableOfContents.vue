<template>
  <n-card v-if="!isMobile" class="widget-card toc-widget" :bordered="false" hoverable v-show="tocStore.tocList.length > 0">
    <template #header>
      <div class="card-header-title">
        <n-icon :color="themeStore.primaryColor" size="20"><ListOutline /></n-icon>
        <span>目录</span>
      </div>
    </template>

    <div class="toc-container">
      <TocNodeRender :nodes="tocTree" />
    </div>
  </n-card>

  <Teleport to="body" v-else>
    <div v-show="tocStore.tocList.length > 0" class="mobile-toc-btn" @click="showDrawer = true">
      <n-icon size="24"><ListOutline /></n-icon>
    </div>

    <n-drawer v-model:show="showDrawer" :width="280" placement="right">
      <n-drawer-content title="文章目录" closable>
        <div class="toc-container">
          <TocNodeRender :nodes="tocTree" />
        </div>
      </n-drawer-content>
    </n-drawer>
  </Teleport>
</template>

<script setup lang="ts">
import { ref, computed, watch, nextTick, onUnmounted, h, type VNode } from 'vue'
import { ListOutline } from '@vicons/ionicons5'
import { useTocStore } from '@/stores/toc.ts'
import { useThemeStore } from '@/stores/modules/theme.ts'
import { useWindowSize } from '@vueuse/core' // 🌟 引入屏幕自适应检测

interface TocNode {
  id: string;
  text: string;
  level: number;
  children: TocNode[];
}

const tocStore = useTocStore()
const themeStore = useThemeStore()
const activeId = ref('')
let isClickScrolling = false
let scrollTimeout: ReturnType<typeof setTimeout>

// 🌟 检测是否为移动端
const { width } = useWindowSize()
const isMobile = computed(() => width.value < 1024)
const showDrawer = ref(false)

const tocTree = computed(() => {
  const tree: TocNode[] = []
  const stack: TocNode[] = []
  tocStore.tocList.forEach(item => {
    const node: TocNode = { ...item, children: [] }
    while (stack.length > 0 && stack[stack.length - 1]!.level >= node.level) {
      stack.pop()
    }
    if (stack.length === 0) tree.push(node)
    else stack[stack.length - 1]!.children.push(node)
    stack.push(node)
  })
  return tree
})

const isPathActive = (node: TocNode): boolean => {
  if (activeId.value === node.id) return true
  return node.children.some(child => isPathActive(child))
}

const TocNodeRender = (props: { nodes: TocNode[] }): VNode | VNode[] => {
  return props.nodes.map(node => {
    const hasChildren = node.children.length > 0
    const isActive = activeId.value === node.id
    const expanded = isPathActive(node)
    const isDirectParent = node.children.some(child => child.id === activeId.value)

    return h('div', { class: 'toc-group', key: node.id }, [
      h('div', {
        class: [
          'toc-item',
          isActive ? 'is-active' : '',
          node.level === Math.min(...tocStore.tocList.map(i => i.level)) ? 'top-level' : 'child-level'
        ],
        onClick: (e: MouseEvent) => {
          e.stopPropagation()
          scrollTo(node.id)
        }
      }, node.text),

      hasChildren ? h('div', {
        class: [
          'toc-children-wrapper',
          expanded ? 'is-expanded' : '',
          isDirectParent ? 'is-direct-parent' : ''
        ]
      }, [
        h('div', { class: 'toc-children' }, [
          h('div', { class: 'toc-children-inner' }, [
            h(TocNodeRender, { nodes: node.children })
          ])
        ])
      ]) : null
    ])
  })
}

const scrollTo = (id: string) => {
  const el = document.getElementById(id)
  if (!el) return

  isClickScrolling = true
  activeId.value = id

  const offset = 84

  const container = document.querySelector('.main-content-layout .n-layout-scroll-container')
      || document.querySelector('.main-content-layout')

  if (container) {
    const containerRect = container.getBoundingClientRect()
    const elRect = el.getBoundingClientRect()
    const targetTop = elRect.top - containerRect.top + container.scrollTop - offset
    container.scrollTo({ top: targetTop, behavior: 'smooth' })
  } else {
    const targetTop = el.getBoundingClientRect().top + window.scrollY - offset
    window.scrollTo({ top: targetTop, behavior: 'smooth' })
  }

  // 🌟 点击后自动关闭移动端的目录抽屉
  if (isMobile.value) {
    showDrawer.value = false
  }

  clearTimeout(scrollTimeout)
  scrollTimeout = setTimeout(() => { isClickScrolling = false }, 800)
}

let observer: IntersectionObserver | null = null
const initObserver = () => {
  if (observer) observer.disconnect()
  observer = new IntersectionObserver((entries) => {
    if (isClickScrolling) return
    const visible = entries.find(e => e.isIntersecting)
    if (visible) activeId.value = visible.target.id
  }, { rootMargin: '-100px 0px -60% 0px', threshold: 0 })
  tocStore.tocList.forEach(item => {
    const el = document.getElementById(item.id)
    if (el) observer?.observe(el)
  })
}

watch(() => tocStore.tocList, () => { nextTick(() => initObserver()) }, { deep: true, immediate: true })
onUnmounted(() => { if (observer) observer.disconnect(); clearTimeout(scrollTimeout) })
</script>

<style scoped>
.toc-container :deep(.toc-group) {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.toc-container :deep(.toc-item) {
  cursor: pointer;
  padding: 6px 12px;
  border-radius: 6px;
  font-size: 14px;
  color: var(--n-text-color);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  line-height: 1.4;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.toc-container :deep(.toc-item:hover) {
  background-color: rgba(136, 136, 136, 0.1);
  color: v-bind('themeStore.primaryColor');
}

.toc-container :deep(.toc-item.is-active) {
  color: v-bind('themeStore.primaryColor');
  font-weight: 600;
  background-color: rgba(136, 136, 136, 0.05);
}

.toc-container :deep(.toc-children-inner) {
  margin-left: 10px;
  padding-left: 8px;
  border-left: 1px solid rgba(136, 136, 136, 0.1);
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 4px;
  margin-bottom: 4px;
  transition: border-color 0.3s ease;
}

.toc-container :deep(.toc-children-wrapper) {
  display: grid;
  grid-template-rows: 0fr;
  transition: grid-template-rows 0.35s ease;
}

.toc-container :deep(.toc-children-wrapper.is-expanded),
.toc-container :deep(.toc-group:hover > .toc-children-wrapper) {
  grid-template-rows: 1fr;
}

.toc-container :deep(.toc-children-wrapper.is-direct-parent > .toc-children > .toc-children-inner) {
  border-left: 2px solid v-bind('themeStore.primaryColor');
}

.toc-container :deep(.toc-children) {
  overflow: hidden;
}

.toc-container :deep(.child-level) {
  font-size: 13px;
  opacity: 0.8;
}

.toc-container :deep(.child-level.is-active) {
  opacity: 1;
}

.card-header-title {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: bold;
}

/* 🌟 新增：移动端悬浮按钮样式 */
.mobile-toc-btn {
  position: fixed;
  right: 20px;
  bottom: 90px; /* 位置通常在你右下角回到顶部按钮的上方 */
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background-color: var(--n-card-color);
  border: 1px solid var(--n-border-color);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  z-index: 999;
  color: v-bind('themeStore.primaryColor');
  transition: all 0.3s ease;
}

html.dark .mobile-toc-btn {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.4);
}
</style>