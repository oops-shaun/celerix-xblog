// src/router/index.ts
import { createRouter, createWebHistory } from 'vue-router'
import { createDiscreteApi } from 'naive-ui'
import constantRoutes from './routes'
import { usePermissionStore } from '@/stores/modules/permission'
import { getUserRoutersApi } from '@/api/login'
import { useUserStore } from "@/stores/modules/user.ts"

// 🌟 引入加载条
const { message, loadingBar } = createDiscreteApi(['message', 'loadingBar'])

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: constantRoutes
})

const whiteList = ['/login']

// ================= 路由前置守卫 =================
router.beforeEach(async (to, from, next) => {
  // 🌟 页面跳转开始，开启顶部进度条
  loadingBar.start()

  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  // 1. 白名单放行逻辑
  if (whiteList.indexOf(to.path) !== -1) {
    // 如果用户试图前往登录页，但本地存在缓存的用户信息（乐观预测其已登录）
    if (to.path === '/login' && localStorage.getItem('admin-userInfo')) {
      // 将其引导至首页，后续非白名单的逻辑会对 HttpOnly Cookie 进行真实的后端鉴权
      next({ path: '/' })
    } else {
      next()
    }
    return
  }

  // 2. 🛡️ 安全审计核心修复：彻底废弃纯前端 LocalStorage 判断，改为依赖真实的后端 API 校验
  // 只要动态路由未生成，说明当前页面实例（如刷新后或新开标签页）尚未与后端进行可信核验
  if (!permissionStore.isRoutesGenerated) {
    // 🌟 修复新增：在请求后端前，先判断本地是否留有登录缓存的痕迹
    // 这用来区分当前是“干干净净的首次访问”还是“之前登录过但 Cookie 失效了”
    const hasLoginRecord = !!localStorage.getItem('admin-userInfo')

    try {
      // 强制向后端请求获取当前用户信息，校验 HttpOnly Cookie 的真实有效性
      await userStore.fetchUserPerms()

      // 身份校验通过后，获取该用户的动态路由
      const res: any = await getUserRoutersApi()
      const backendMenus = res.data?.menus || []
      const menus = backendMenus.filter((menu: { path: string }) => {
        if (menu.path === 'settings') return userStore.can('system:settings:query') || userStore.can('system:settings:edit')
        if (menu.path === 'write') return userStore.can('content:article:add') || userStore.can('content:article:edit')
        return true
      })
      permissionStore.buildRoutes(menus, router)

      // 放行并确保动态路由挂载完成
      next({ ...to, replace: true })
    } catch (error) {
      // 💥 鉴权失败：Cookie 过期、未携带、或者是攻击者手动伪造了 LocalStorage
      // 执行清理操作，防止脏数据残留，实现“自愈合”
      permissionStore.clearRoutes()
      userStore.clearLocalState()

      // 🌟 修复 1：仅当本地曾有过登录痕迹时，才弹出过期报错；首次访问默默重定向即可
      if (hasLoginRecord) {
        message.error('认证已过期或未授权，请重新登录')
      }

      loadingBar.error() // 异常时变红

      // 🌟 修复 2：去除 redirect 参数，直接跳转到 /login
      next('/login')
    }
  } else {
    // 3. 当前会话已在后端鉴权成功过，处理正常的页面跳转
    const cannotWrite = to.name === 'write' && !userStore.can(to.query.id ? 'content:article:edit' : 'content:article:add')
    if (to.matched.length === 0 || cannotWrite) {
      message.error('页面不存在或无访问权限')
      loadingBar.error()
      next('/dashboard')
    } else {
      next()
    }
  }
})

// ================= 路由后置钩子 =================
router.afterEach(() => {
  // 🌟 路由跳转成功，进度条读满消失
  loadingBar.finish()
})

router.onError(() => {
  // 🌟 路由出错，进度条报错变红
  loadingBar.error()
})

export default router