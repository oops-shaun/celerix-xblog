import type { RouteRecordRaw } from 'vue-router'

// 基础静态路由 (仅包含公共页面和骨架)
export const constantRoutes: Array<RouteRecordRaw> = [
    {
        path: '/login',
        name: 'Login',
        component: () => import('@/views/Login/index.vue'),
        meta: { title: '系统登录', hidden: true }
    },
    {
        path: '/',
        name: 'Layout',
        component: () => import('@/layout/index.vue'),
        redirect: '/dashboard',
        children: [
            {
                path: 'dashboard',
                name: 'Dashboard',
                component: () => import('@/views/Dashboard/index.vue'),
                // Dashboard 无需 perms 标识，所有登录用户默认享有
                meta: { title: '工作台', icon: 'SpeedometerOutline' }
            }
        ]
    }
]

export default constantRoutes