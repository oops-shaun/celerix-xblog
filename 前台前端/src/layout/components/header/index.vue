<template>
  <header class="header-wrapper" :class="{ 'header-hidden': !isHeaderVisible, 'is-dark': themeStore.isDark }">
    <n-flex justify="space-between" align="center" class="header-container">

      <n-flex align="center">
        <n-button class="mobile-menu-btn" text style="font-size: 26px; margin-right: 12px;" @click="showMobileDrawer = true">
          <n-icon><MenuOutline /></n-icon>
        </n-button>

        <RouterLink to="/home" class="router-link">
          <span class="logo" @click="handleLogoClick">{{ siteStore.siteInfo.siteName || "个人博客"}}</span>
        </RouterLink>
      </n-flex>

      <n-flex justify="center" align="center" :size="24" class="nav-menu">
        <RouterLink to="/home" class="nav-item" active-class="active" @click="handleLogoClick">首页</RouterLink>
        <RouterLink to="/archives" class="nav-item" active-class="active">归档</RouterLink>
        <RouterLink to="/talks" class="nav-item" active-class="active">说说</RouterLink>
        <RouterLink to="/albums" class="nav-item" active-class="active">相册</RouterLink>
        <RouterLink to="/message-board" class="nav-item" active-class="active">留言板</RouterLink>
        <RouterLink to="/link" class="nav-item" active-class="active">友链</RouterLink>
        <RouterLink to="/projects" class="nav-item" active-class="active">项目</RouterLink>
      </n-flex>

      <n-flex align="center" :size="16">
        <div class="header-right hide-on-mobile">
          <ThemeSettings />
        </div>
        <n-button circle text style="font-size: 22px;" @click="searchModalRef?.open()">
          <n-icon><SearchOutline /></n-icon>
        </n-button>

        <n-dropdown v-if="userStore.isLoggedIn" :options="userOptions" @select="handleUserSelect">
          <n-avatar
              round
              size="medium"
              :src="userStore.userInfo?.avatar"
              class="user-avatar"
              bordered
          />
        </n-dropdown>

        <n-button v-else type="primary" secondary round @click="userStore.showLoginModal = true" class="login-btn">
          <template #icon>
            <n-icon><LogInOutline /></n-icon>
          </template>
          <span class="hide-on-mobile-text">登录/注册</span>
        </n-button>
      </n-flex>
    </n-flex>

    <n-drawer v-model:show="showMobileDrawer" width="240" placement="left">
      <n-drawer-content :title="siteStore.siteInfo.siteName || '个人博客'" closable>
        <n-menu
            :options="mobileMenuOptions"
            :value="route.path"
            @update:value="handleMobileMenuClick"
        />
        <template #footer>
          <n-space align="center" justify="space-between" style="width: 100%;">
            <span>深色模式</span>
            <ThemeSettings />
          </n-space>
        </template>
      </n-drawer-content>
    </n-drawer>

    <LoginModal />
    <UserCenterModal />
    <SearchModal ref="searchModalRef" />
  </header>
</template>

<script setup lang="ts">
import { computed, h, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { SearchOutline, LogInOutline, LogOutOutline, PersonOutline, MenuOutline } from '@vicons/ionicons5' // 🌟 补充了 MenuOutline
import { useThemeStore } from '@/stores/modules/theme'
import { useUserStore } from '@/stores/user'
import { useSiteStore } from '@/stores/modules/site'
import { NIcon, useMessage } from 'naive-ui'
import LoginModal from '@/components/LoginModal/index.vue'
import SearchModal from '@/components/SearchModal/index.vue'
import UserCenterModal from '@/components/UserCenterModal/index.vue'

const props = defineProps<{ manualHidden?: boolean }>()
const themeStore = useThemeStore()
const userStore = useUserStore()
const siteStore = useSiteStore()
const message = useMessage()
const route = useRoute()
const router = useRouter()

const searchModalRef = ref<InstanceType<typeof SearchModal> | null>(null)

const isHeaderVisible = computed(() => !props.manualHidden)

const renderIcon = (icon: any) => {
  return () => h(NIcon, null, { default: () => h(icon) })
}

// Logo 点击处理逻辑
const handleLogoClick = () => {
  if (route.path === '/home' || route.path === '/') {
    message.info('你已经在首页了哦~', {
      duration: 2000,
      showIcon: true
    })
  } else {
    router.push('/home')
  }
}

// 🌟 移动端抽屉逻辑封装 (解耦，不污染核心登录逻辑)
const showMobileDrawer = ref(false)
const mobileMenuOptions = [
  { label: '首页', key: '/home' },
  { label: '归档', key: '/archives' },
  { label: '说说', key: '/talks' },
  { label: '相册', key: '/albums' },
  { label: '留言板', key: '/message-board' },
  { label: '友链', key: '/link' },
  { label: '项目', key: '/projects' }
]

const handleMobileMenuClick = (key: string) => {
  router.push(key)
  showMobileDrawer.value = false
}

// 用户下拉菜单配置
const userOptions = [
  { label: '个人中心', key: 'userCenter', icon: renderIcon(PersonOutline) },
  { label: '退出登录', key: 'logout', icon: renderIcon(LogOutOutline) }
]

// 下拉菜单点击事件处理逻辑
const handleUserSelect = async (key: string) => {
  if (key === 'logout') {
    await userStore.logout()
    message.success('已退出登录')
  } else if (key === 'userCenter') {
    userStore.showUserCenterModal = true
  }
}
</script>

<style scoped>
/* =========== 原始核心样式 (严格保持不变) =========== */
.header-wrapper {
  position: fixed; top: 0; left: 0; width: 100%; height: 64px;
  background-color: rgba(255, 255, 255, 0.85); backdrop-filter: blur(8px);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08); z-index: 1000;
  transition: transform 0.4s cubic-bezier(0.4, 0, 0.2, 1), background-color 0.4s, border-color 0.4s;
  color: var(--n-text-color);
}
.header-wrapper.is-dark {
  background-color: rgba(16, 16, 20, 0.95);
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.5);
  border-bottom: 1px solid var(--n-border-color);
}
.header-hidden { transform: translateY(-100%); }
.header-container { height: 100%; padding: 0 24px; max-width: 1650px; margin: 0 auto; }
.router-link { text-decoration: none; display: flex; }
.logo { font-size: 22px; font-weight: 700; color: v-bind('themeStore.primaryColor'); transition: color 0.3s; }
.nav-item {
  font-size: 16px; text-decoration: none; color: inherit; padding: 6px 12px;
  border-radius: 8px; transition: all 0.3s cubic-bezier(0.25, 0.8, 0.25, 1);
}
.nav-item:hover { color: v-bind('themeStore.primaryColor') !important; background-color: rgba(136, 136, 136, 0.1); }
.nav-item.active { color: v-bind('themeStore.primaryColor') !important; font-weight: 600; }
.user-avatar { cursor: pointer; transition: transform 0.3s; border-color: var(--n-border-color); }
.user-avatar:hover { transform: scale(1.1); border-color: v-bind('themeStore.primaryColor'); }

/* =========== 🌟 新增：优雅的媒体查询响应式控制 =========== */
.mobile-menu-btn {
  display: none; /* PC端默认隐藏汉堡按钮 */
}

@media (max-width: 1024px) {
  .nav-menu { display: none !important; } /* 隐藏中间横向菜单 */
  .mobile-menu-btn { display: flex; } /* 显示汉堡按钮 */
  .hide-on-mobile { display: none !important; } /* 隐藏PC端右侧独立的主题切换按钮 */
  .hide-on-mobile-text { display: none; } /* 登录按钮只保留图标，隐藏文字省空间 */
  .login-btn { padding: 0 10px; } /* 缩小登录按钮内边距 */
  .header-container { padding: 0 16px; } /* 稍微缩小手机端两侧的安全边距 */
}
</style>