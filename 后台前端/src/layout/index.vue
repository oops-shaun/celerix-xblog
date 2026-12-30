<template>
  <n-layout has-sider position="absolute" class="admin-layout">
    <n-layout-sider
        v-if="!isMobile"
        bordered
        collapse-mode="width"
        :collapsed-width="64"
        :width="220"
        :collapsed="collapsed"
        show-trigger="bar"
        @collapse="collapsed = true"
        @expand="collapsed = false"
    >
      <div class="logo">
        <span v-if="!collapsed" class="logo-text">CeleriX Admin</span>
        <span v-else class="logo-text-short">CX</span>
      </div>
      <n-menu
          :collapsed="collapsed"
          :collapsed-width="64"
          :collapsed-icon-size="22"
          :options="menuOptions"
          :value="activeMenu"
          @update:value="handleMenuClick"
      />
    </n-layout-sider>

    <n-drawer v-model:show="showMobileMenu" placement="left" :width="240" display-directive="show">
      <n-drawer-content :body-content-style="{ padding: 0 }">
        <div class="logo">
          <span class="logo-text">CeleriX Admin</span>
        </div>
        <n-menu
            :collapsed="false"
            :collapsed-icon-size="22"
            :options="menuOptions"
            :value="activeMenu"
            @update:value="handleMenuClick"
        />
      </n-drawer-content>
    </n-drawer>

    <n-layout>
      <n-layout-header bordered class="layout-header">
        <div class="header-left">
          <n-button quaternary circle @click="toggleMenu">
            <template #icon><n-icon :component="MenuOutline" /></template>
          </n-button>

          <n-breadcrumb class="hidden-xs">
            <n-breadcrumb-item @click="router.push('/dashboard')" style="cursor: pointer">
              首页
            </n-breadcrumb-item>
            <n-breadcrumb-item>{{ route.meta.title || '工作台' }}</n-breadcrumb-item>
          </n-breadcrumb>
        </div>

        <div class="header-right">
          <n-popover trigger="click" placement="bottom-end" :width="240">
            <template #trigger>
              <n-button quaternary circle>
                <template #icon><n-icon :component="ColorPaletteOutline" /></template>
              </n-button>
            </template>
            <div class="settings-container">
              <div class="settings-item">
                <span class="label">主题色定制</span>
                <n-color-picker :value="themeStore.primaryColor" :modes="['hex']" @update:value="handleColorChange" />
              </div>
              <div class="preset-colors">
                <div v-for="color in presets" :key="color" class="color-dot" :style="{ backgroundColor: color }" @click="handleColorChange(color)">
                  <n-icon v-if="themeStore.primaryColor === color" :component="CheckmarkOutline" color="#fff" />
                </div>
              </div>
            </div>
          </n-popover>

          <n-button quaternary circle :disabled="themeStore.isTransitioning" @click="handleToggleDark">
            <template #icon><n-icon :component="themeStore.isDark ? SunnyOutline : MoonOutline" /></template>
          </n-button>

          <n-dropdown :options="avatarOptions" @select="handleAvatarSelect">
            <n-avatar round size="small" :src="userStore.userInfo?.avatar || 'https://07akioni.oss-cn-beijing.aliyuncs.com/07akioni.jpeg'" class="admin-avatar" />
          </n-dropdown>
        </div>
      </n-layout-header>

      <n-layout-content content-style="padding: 24px;" class="layout-content" :native-scrollbar="false">
        <router-view v-slot="{ Component, route }" v-if="isRouterAlive">
          <transition name="fade-slide" mode="out-in">
            <component :is="Component" :key="route.fullPath" />
          </transition>
        </router-view>
      </n-layout-content>
    </n-layout>

    <UserCenterModal v-model:visible="showUserCenterModal" />

    <n-modal
        v-model:show="userStore.showReloginModal"
        preset="card"
        title="会话已过期"
        style="width: 400px"
        :mask-closable="false"
        :close-on-esc="false"
    >
      <n-alert type="warning" :show-icon="true" style="margin-bottom: 20px;">
        您的登录状态已失效。为了保护您当前页面未保存的数据，请在此重新验证密码。
      </n-alert>

      <n-form ref="reloginFormRef" :model="reloginForm" :rules="reloginRules">
        <n-form-item label="账号" path="userName">
          <n-input v-model:value="reloginForm.userName" placeholder="请输入账号" />
        </n-form-item>
        <n-form-item label="密码" path="passWord">
          <n-input
              v-model:value="reloginForm.passWord"
              type="password"
              show-password-on="click"
              placeholder="请输入密码"
              @keyup.enter="handleRelogin"
          />
        </n-form-item>
      </n-form>

      <template #footer>
        <n-space justify="end">
          <n-button @click="forceLogout">放弃数据并退出</n-button>
          <n-button type="primary" :loading="reloginLoading" @click="handleRelogin">重新认证</n-button>
        </n-space>
      </template>
    </n-modal>
  </n-layout>
</template>

<script setup lang="ts">
import { ref, h, nextTick, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { NIcon, useMessage } from 'naive-ui'
import { MenuOutline, LogOutOutline, MoonOutline, SunnyOutline, PersonCircleOutline, ColorPaletteOutline, CheckmarkOutline } from '@vicons/ionicons5'
import { useThemeStore } from '@/stores/modules/theme'
import { useUserStore } from '@/stores/modules/user'
import { usePermissionStore } from '@/stores/modules/permission'
import { useWindowSize } from '@vueuse/core'
import UserCenterModal from '@/components/UserCenterModal/index.vue'

const route = useRoute()
const router = useRouter()
const message = useMessage()
const themeStore = useThemeStore()
const userStore = useUserStore()
const permissionStore = usePermissionStore()

// 响应式屏幕适配逻辑
const { width } = useWindowSize()
const isMobile = computed(() => width.value < 900)
const showMobileMenu = ref(false)
const collapsed = ref(false)

const menuOptions = computed(() => permissionStore.menus)
const activeMenu = computed(() => route.name as string)

const isRouterAlive = ref(true)
const reload = () => {
  isRouterAlive.value = false
  nextTick(() => {
    isRouterAlive.value = true
  })
}

// 菜单点击响应：移动端自动收起
const handleMenuClick = (key: string) => {
  router.push({ name: key })
  if (isMobile.value) {
    showMobileMenu.value = false
  }
}

// 侧边栏/抽屉切换逻辑
const toggleMenu = () => {
  if (isMobile.value) {
    showMobileMenu.value = !showMobileMenu.value
  } else {
    collapsed.value = !collapsed.value
  }
}

const renderIcon = (iconName: any) => () => h(NIcon, null, { default: () => h(iconName) })

const showUserCenterModal = ref(false)

const avatarOptions = [
  { label: '个人中心', key: 'profile', icon: renderIcon(PersonCircleOutline) },
  { label: '退出登录', key: 'logout', icon: renderIcon(LogOutOutline) }
]

const handleAvatarSelect = (key: string) => {
  if (key === 'profile') {
    showUserCenterModal.value = true
  } else if (key === 'logout') {
    userStore.logout().then(() => router.push('/login'))
  }
}

const presets = ['#18a058', '#2080f0', '#f0a020', '#d03050', '#7030a0']
const handleColorChange = (color: string) => themeStore.setPrimaryColor(color)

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
      { clipPath: themeStore.isDark ? clipPath : [...clipPath].reverse() },
      { duration: 500, easing: 'ease-in-out', pseudoElement: themeStore.isDark ? '::view-transition-new(root)' : '::view-transition-old(root)', fill: 'forwards' }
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

// ======== 重新认证逻辑 ========

const reloginForm = ref({
  userName: '',
  passWord: ''
})

const reloginLoading = ref(false)
const reloginFormRef = ref()
const reloginRules = {
  userName: { required: true, message: '账号不可为空', trigger: ['input', 'blur'] },
  passWord: { required: true, message: '请输入密码', trigger: ['input', 'blur'] }
}

watch(() => userStore.showReloginModal, (show) => {
  if (show) {
    reloginForm.value.userName = userStore.userInfo?.userName || ''
    reloginForm.value.passWord = ''
  }
}, { immediate: true })

const handleRelogin = () => {
  reloginFormRef.value?.validate(async (errors: any) => {
    if (!errors) {
      reloginLoading.value = true
      try {
        const success = await userStore.silentLogin(reloginForm.value)
        if (success) {
          message.success('身份验证成功，正在同步数据...')
          reloginForm.value.passWord = ''

          if (route.name !== 'write') {
            reload()
          }
        } else {
          message.error('验证失败，请检查账号密码')
        }
      } finally {
        reloginLoading.value = false
      }
    }
  })
}

const forceLogout = () => {
  userStore.showReloginModal = false
  userStore.logout().then(() => router.replace('/login'))
}
</script>

<style scoped>
.admin-layout { height: 100vh; }
.logo { height: 64px; display: flex; align-items: center; justify-content: center; font-size: 20px; font-weight: 600; color: var(--n-text-color); letter-spacing: 1px; border-bottom: 1px solid var(--n-border-color); box-sizing: border-box; }
.layout-header { height: 64px; display: flex; align-items: center; justify-content: space-between; padding: 0 24px; box-sizing: border-box; }
.header-left, .header-right { display: flex; align-items: center; gap: 16px; }
.admin-avatar { cursor: pointer; transition: transform 0.2s; }
.admin-avatar:hover { transform: scale(1.05); }
.layout-content { background-color: var(--n-color-modal); }
.fade-slide-enter-active, .fade-slide-leave-active { transition: opacity 0.3s cubic-bezier(0.4, 0, 0.2, 1), transform 0.3s cubic-bezier(0.4, 0, 0.2, 1); }
.fade-slide-enter-from { opacity: 0; transform: translateX(-15px); }
.fade-slide-leave-to { opacity: 0; transform: translateX(15px); }
.settings-container { padding: 4px; }
.settings-item { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
.label { font-weight: 600; font-size: 14px; color: var(--n-text-color); }
.preset-colors { display: grid; grid-template-columns: repeat(5, 1fr); gap: 8px; }
.color-dot { width: 32px; height: 32px; border-radius: 6px; cursor: pointer; display: flex; align-items: center; justify-content: center; transition: transform 0.2s; }
.color-dot:hover { transform: scale(1.1); }

/* 移动端下隐藏面包屑，避免太拥挤 */
@media (max-width: 600px) {
  .hidden-xs { display: none !important; }
}
</style>
