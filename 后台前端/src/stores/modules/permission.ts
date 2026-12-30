import { defineStore } from 'pinia'
import { ref, h } from 'vue'
import { RouterView, type Router, type RouteRecordRaw } from 'vue-router'
import { NIcon } from 'naive-ui'
import * as Icons from '@vicons/ionicons5'
import { constantRoutes } from '@/router/routes'

// Vite 动态扫描所有的视图组件
const viewModules = import.meta.glob('@/views/**/*.vue')

// 🌟 【核心解法 1】预处理一个全小写的映射表，用于忽略大小写的组件匹配
const viewModulesMap = Object.keys(viewModules).reduce((map, key) => {
    map[key.toLowerCase()] = viewModules[key]
    return map
}, {} as Record<string, any>)

export const usePermissionStore = defineStore('permission', () => {
    const menus = ref<any[]>([])
    const isRoutesGenerated = ref(false)
    const removeRoutes: Array<() => void> = []

    const renderIcon = (iconName: string) => {
        const icon = (Icons as any)[iconName]
        return icon ? () => h(NIcon, null, { default: () => h(icon) }) : undefined
    }

    // 1. 严格按照 Menu.java 实体类映射 Vue Router 格式
    const transformRoutes = (routes: any[]): RouteRecordRaw[] => {
        return routes.map(route => {
            const routeRecord: any = {
                path: route.path,
                name: route.path,
                meta: {
                    title: route.menuName,
                    icon: route.icon,
                    hidden: route.visible === '1'
                }
            }

            // 映射组件实体
            if (route.component && route.component !== 'Layout' && route.component !== '') {
                // 统一转小写，消除前后端命名规范带来的差异
                const componentStr = route.component.toLowerCase()

                // 🌟 【核心解法 2】智能探测候选路径
                // 兼容 "system/menu.vue" 和 "system/menu/index.vue" 两种常见工程结构
                const candidates = [
                    `/src/views/${componentStr}.vue`,
                    `/src/views/${componentStr}/index.vue`
                ]

                let matchedComponent = null
                for (const candidate of candidates) {
                    if (viewModulesMap[candidate]) {
                        matchedComponent = viewModulesMap[candidate]
                        break
                    }
                }

                if (matchedComponent) {
                    routeRecord.component = matchedComponent
                } else {
                    console.warn(`未找到视图组件: ${route.component}，已尝试探测路径: ${candidates.join(', ')}`)
                    // 找不到组件时给个默认渲染器，防止整个路由崩溃白屏
                    routeRecord.component = () => Promise.resolve({ render: () => h('div', { style: 'padding: 20px' }, `组件未找到: ${route.component}`) })
                }
            } else {
                // 如果后端 component 为空或是目录，必须提供 RouterView 占位
                routeRecord.component = () => Promise.resolve({ render: () => h(RouterView) })
            }

            // 递归处理 children
            if (route.children && route.children.length > 0) {
                routeRecord.children = transformRoutes(route.children)
            }

            return routeRecord as RouteRecordRaw
        })
    }

    // 2. 将路由树转化为 Naive UI Menu 组件所需格式
    const generateMenu = (routesList: RouteRecordRaw[]) => {
        const menuOptions: any[] = []
        for (const item of routesList) {
            if (item.meta?.hidden) continue

            const menu: any = {
                label: item.meta?.title,
                key: item.name,
                icon: item.meta?.icon ? renderIcon(item.meta.icon as string) : undefined
            }

            if (item.children && item.children.length > 0) {
                const children = generateMenu(item.children)
                if (children.length > 0) menu.children = children
            }
            menuOptions.push(menu)
        }
        return menuOptions
    }

    // 3. 构建路由与菜单
    const buildRoutes = (backendMenus: any[], router: Router) => {
        clearRoutes()
        const accessedRoutes = transformRoutes(backendMenus)

        const layoutRoute = constantRoutes.find(r => r.name === 'Layout')
        const allLayoutChildren = [...(layoutRoute?.children || []), ...accessedRoutes]

        menus.value = generateMenu(allLayoutChildren)
        accessedRoutes.forEach(route => removeRoutes.push(router.addRoute('Layout', route)))
        isRoutesGenerated.value = true
    }

    const clearRoutes = () => {
        removeRoutes.splice(0).forEach(remove => remove())
        menus.value = []
        isRoutesGenerated.value = false
    }

    return { menus, isRoutesGenerated, buildRoutes, clearRoutes }
})