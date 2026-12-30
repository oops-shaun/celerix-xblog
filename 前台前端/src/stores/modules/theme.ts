import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { darkTheme, type GlobalThemeOverrides } from 'naive-ui'

export const useThemeStore = defineStore('theme', () => {
    // 1. 状态定义
    const isDark = ref(localStorage.getItem('theme-mode') === 'dark')
    const primaryColor = ref(localStorage.getItem('theme-color') || '#18a058')
    const isTransitioning = ref(false)

    // 2. Naive UI 主题计算
    const activeTheme = computed(() => (isDark.value ? darkTheme : null))

    // 3. 动态生成主题覆盖变量
    const themeOverrides = computed<GlobalThemeOverrides>(() => ({
        common: {
            primaryColor: primaryColor.value,
            primaryColorHover: primaryColor.value, // 这里可以写逻辑计算减淡颜色
            primaryColorPressed: primaryColor.value, // 这里可以写逻辑计算加深颜色
            borderRadius: '12px'
        }
    }))

    // 4. 切换操作
    const toggleDark = () => {
        isDark.value = !isDark.value
        localStorage.setItem('theme-mode', isDark.value ? 'dark' : 'light')
    }

    const setPrimaryColor = (color: string) => {
        primaryColor.value = color
        localStorage.setItem('theme-color', color)
    }

    return { isDark, primaryColor, activeTheme, themeOverrides, toggleDark, setPrimaryColor, isTransitioning }
})