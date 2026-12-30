<template>
  <div class="theme-settings">
    <n-popover trigger="click" placement="bottom-end" :width="240">
      <template #trigger>
        <n-button quaternary circle>
          <template #icon>
            <n-icon :component="ColorPaletteOutline" />
          </template>
        </n-button>
      </template>
      <div class="settings-container">
        <div class="settings-item">
          <span class="label">主题色定制</span>
          <n-color-picker
              :value="themeStore.primaryColor"
              :modes="['hex']"
              @update:value="handleColorChange"
          />
        </div>
        <div class="preset-colors">
          <div
              v-for="color in presets"
              :key="color"
              class="color-dot"
              :style="{ backgroundColor: color }"
              @click="handleColorChange(color)"
          >
            <n-icon v-if="themeStore.primaryColor === color" :component="CheckmarkOutline" color="#fff" />
          </div>
        </div>
      </div>
    </n-popover>

    <n-button
        quaternary
        circle
        :disabled="themeStore.isTransitioning"
        @click="handleToggleDark"
    >
      <template #icon>
        <n-icon :component="themeStore.isDark ? SunnyOutline : MoonOutline" />
      </template>
    </n-button>
  </div>
</template>

<script setup lang="ts">
import { useThemeStore } from '@/stores/modules/theme'
import { nextTick } from 'vue'
import {
  MoonOutline,
  SunnyOutline,
  ColorPaletteOutline,
  CheckmarkOutline
} from '@vicons/ionicons5'

const themeStore = useThemeStore()
const presets = ['#18a058', '#2080f0', '#f0a020', '#d03050', '#7030a0']

const handleColorChange = (color: string) => {
  themeStore.setPrimaryColor(color)
}

const getElementCenter = (element: HTMLElement | null) => {
  if (!element) return null

  const rect = element.getBoundingClientRect()
  if (rect.width === 0 && rect.height === 0) return null

  return {
    x: rect.left + rect.width / 2,
    y: rect.top + rect.height / 2
  }
}

const handleToggleDark = async (event: MouseEvent) => {
  if (themeStore.isTransitioning) return

  if (!document.startViewTransition) {
    themeStore.toggleDark()
    return
  }

  themeStore.isTransitioning = true

  const trigger = event.currentTarget instanceof HTMLElement ? event.currentTarget : null
  const initialOrigin = getElementCenter(trigger) ?? {
    x: event.clientX,
    y: event.clientY
  }

  document.documentElement.classList.add('disable-transition')

  let transition: ViewTransition | undefined
  let animation: Animation | undefined

  try {
    transition = document.startViewTransition(async () => {
      themeStore.toggleDark()
      await nextTick()
    })

    await transition.ready

    const { x, y } = themeStore.isDark
      ? getElementCenter(trigger) ?? initialOrigin
      : initialOrigin
    const viewportWidth = innerWidth
    const viewportHeight = innerHeight
    const endRadius = Math.hypot(
      Math.max(x, viewportWidth - x),
      Math.max(y, viewportHeight - y)
    )
    const radiusReference = Math.hypot(viewportWidth, viewportHeight) / Math.SQRT2
    const xPercent = x / viewportWidth * 100
    const yPercent = y / viewportHeight * 100
    const endRadiusPercent = endRadius / radiusReference * 100

    const clipPath = [
      `circle(0% at ${xPercent}% ${yPercent}%)`,
      `circle(${endRadiusPercent}% at ${xPercent}% ${yPercent}%)`,
    ]

    animation = document.documentElement.animate(
      {
        clipPath: themeStore.isDark ? clipPath : [...clipPath].reverse(),
      },
      {
        duration: 500,
        easing: 'ease-in-out',
        pseudoElement: themeStore.isDark
            ? '::view-transition-new(root)'
            : '::view-transition-old(root)',
        fill: 'forwards'
      }
    )

    await transition.finished
  } catch (error) {
    await transition?.finished.catch(() => undefined)

    if (!(error instanceof DOMException && ['AbortError', 'InvalidStateError'].includes(error.name))) {
      console.error('主题切换动画执行失败:', error)
    }
  } finally {
    animation?.cancel()
    document.documentElement.classList.remove('disable-transition')
    themeStore.isTransitioning = false
  }
}
</script>

<style scoped>
.theme-settings { display: flex; align-items: center; gap: 8px; }
.settings-container { padding: 4px; }
.settings-item { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
.label { font-weight: bold; font-size: 14px; }
.preset-colors { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; }
.color-dot { width: 32px; height: 32px; border-radius: 6px; cursor: pointer; display: flex; align-items: center; justify-content: center; transition: transform 0.2s; }
.color-dot:hover { transform: scale(1.1); }
</style>
