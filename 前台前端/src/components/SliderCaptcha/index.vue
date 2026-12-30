<template>
  <div class="slider-captcha" :class="{ success: isSuccess, 'is-dark': themeStore.isDark }" ref="containerRef">
    <div class="slider-bg" :style="{ width: dragOffset + 'px' }"></div>
    <div class="slider-text" :class="{ 'text-success': isSuccess }">
      {{ isSuccess ? '验证通过' : '请按住滑块，拖动到最右边' }}
    </div>
    <div
        class="slider-thumb"
        :class="{ dragging: isDragging }"
        :style="{ transform: `translateX(${dragOffset}px)` }"
        @mousedown="onDragStart"
        @touchstart="onDragStart"
    >
      <n-icon size="18" :color="isSuccess ? themeStore.primaryColor : 'var(--n-text-color-3)'">
        <CheckmarkOutline v-if="isSuccess" />
        <ChevronForwardOutline v-else />
      </n-icon>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { ChevronForwardOutline, CheckmarkOutline } from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'

const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits(['update:modelValue'])
const themeStore = useThemeStore()

const containerRef = ref<HTMLElement | null>(null)
const isDragging = ref(false)
const isSuccess = ref(props.modelValue)
const dragOffset = ref(0)
const maxOffset = ref(0)
const startX = ref(0)

const onDragStart = (e: MouseEvent | TouchEvent) => {
  if (isSuccess.value) return
  isDragging.value = true

  // 🌟 修复：使用 ?? 0 提供备选值，确保一定是 number
  const clientX = e instanceof MouseEvent ? e.clientX : (e.touches?.[0]?.clientX ?? 0)
  startX.value = clientX

  if (containerRef.value) {
    maxOffset.value = containerRef.value.offsetWidth - 40
  }
}
const onDragMove = (e: MouseEvent | TouchEvent) => {
  if (!isDragging.value || isSuccess.value) return

  // 🌟 修复：同上，确保 currentX 不会是 undefined
  const currentX = e instanceof MouseEvent ? e.clientX : (e.touches?.[0]?.clientX ?? 0)
  let offset = currentX - startX.value

  if (offset < 0) offset = 0
  if (offset >= maxOffset.value) {
    offset = maxOffset.value
    isSuccess.value = true
    isDragging.value = false
    emit('update:modelValue', true)
  }
  dragOffset.value = offset
}

const onDragEnd = () => {
  if (!isDragging.value || isSuccess.value) return
  isDragging.value = false
  // 验证失败，滑块回弹
  dragOffset.value = 0
}

// 暴露重置方法供外部表单切换时使用
const reset = () => {
  isSuccess.value = false
  dragOffset.value = 0
  emit('update:modelValue', false)
}
defineExpose({ reset })

onMounted(() => {
  window.addEventListener('mousemove', onDragMove)
  window.addEventListener('mouseup', onDragEnd)
  window.addEventListener('touchmove', onDragMove, { passive: false })
  window.addEventListener('touchend', onDragEnd)
})

onUnmounted(() => {
  window.removeEventListener('mousemove', onDragMove)
  window.removeEventListener('mouseup', onDragEnd)
  window.removeEventListener('touchmove', onDragMove)
  window.removeEventListener('touchend', onDragEnd)
})
</script>

<style scoped>
.slider-captcha {
  position: relative;
  width: 100%;
  height: 40px;
  background-color: rgba(136, 136, 136, 0.1);
  border: 1px solid var(--n-border-color);
  border-radius: 8px;
  overflow: hidden;
  user-select: none;
}
.slider-captcha.is-dark {
  background-color: rgba(0, 0, 0, 0.2);
}
.slider-bg {
  position: absolute;
  top: 0; left: 0; height: 100%;
  background-color: v-bind('themeStore.primaryColor + "30"'); /* 30 是透明度 HEX */
  border-right: 1px solid v-bind('themeStore.primaryColor');
}
.slider-captcha.success .slider-bg {
  background-color: v-bind('themeStore.primaryColor + "20"');
}
.slider-text {
  position: absolute;
  top: 0; left: 0; width: 100%; height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  color: var(--n-text-color-3);
  z-index: 1;
  pointer-events: none;
}
.slider-text.text-success {
  color: v-bind('themeStore.primaryColor');
  font-weight: bold;
}
.slider-thumb {
  position: absolute;
  top: 0; left: 0;
  width: 40px; height: 38px;
  background-color: var(--n-card-color);
  border-right: 1px solid var(--n-border-color);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: grab;
  z-index: 2;
  box-shadow: 2px 0 8px rgba(0, 0, 0, 0.05);
  transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.slider-thumb.dragging {
  transition: none; /* 拖拽时取消动画，保证跟手 */
  cursor: grabbing;
}
.slider-captcha.success .slider-thumb {
  cursor: not-allowed;
  border-right: none;
  border-left: 1px solid v-bind('themeStore.primaryColor');
}
</style>