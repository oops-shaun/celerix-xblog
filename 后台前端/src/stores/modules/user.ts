import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { loginApi, getUserPermsApi, logoutApi } from '@/api/login'
import type { AdminUserLoginDto, UserInfoVo } from '@/types/entity'
import { usePermissionStore } from "@/stores/modules/permission"

export const useUserStore = defineStore('admin-user', () => {
    // 🌟 核心修改：移除 token 和 tokenHead 的 ref 及读取操作
    const userInfo = ref<UserInfoVo | null>(JSON.parse(localStorage.getItem('admin-userInfo') || 'null'))

    const roles = ref<string[]>(JSON.parse(localStorage.getItem('admin-roles') || '[]'))
    const permissions = ref<string[]>(JSON.parse(localStorage.getItem('admin-permissions') || '[]'))

    const isSuperAdmin = computed(() => String(userInfo.value?.id) === '1')
    const can = (permission: string) => isSuperAdmin.value || permissions.value.includes(permission)
    const showReloginModal = ref(false)

    /**
     * 🌟 核心修复：专门用于弹窗内的静默续期登录
     */
    const silentLogin = async (loginForm: AdminUserLoginDto) => {
        const res = await loginApi(loginForm)
        if (res.code === 200) {
            // 🌟 核心修改：不再接管和保存 token
            const previousId = userInfo.value?.id
            const previousPermissions = permissions.value
            await fetchUserPerms()
            showReloginModal.value = false
            if (previousId !== userInfo.value?.id || previousPermissions.length !== permissions.value.length
                || previousPermissions.some(p => !permissions.value.includes(p))) {
                if (previousId !== userInfo.value?.id) localStorage.removeItem('article_full_form_draft')
                window.location.replace('/dashboard')
            }
            return true
        }
        return false
    }

    const clearLocalState = () => {

        userInfo.value = null
        roles.value = []
        permissions.value = []

        localStorage.removeItem('admin-userInfo')
        localStorage.removeItem('admin-roles')
        localStorage.removeItem('admin-permissions')

        // 🛡️ 【安全审计修复】：管理员登出或 Token 失效时，强制清理本地编辑器的自动保存快照，防止敏感数据在公共设备泄漏
        localStorage.removeItem('article_full_form_draft')
    }

    const login = async (loginForm: AdminUserLoginDto) => {
        const res = await loginApi(loginForm)
        if (res.code === 200) {
            // 🌟 核心修改：不再接管和保存 token
            await fetchUserPerms()
        } else {
            return Promise.reject(new Error(res.msg || '登录失败'))
        }
    }

    const fetchUserPerms = async () => {
        const res = await getUserPermsApi()
        if (res.code === 200 && res.data) {
            userInfo.value = res.data.user
            roles.value = res.data.roles || []
            permissions.value = res.data.permissions || []

            localStorage.setItem('admin-userInfo', JSON.stringify(userInfo.value))
            localStorage.setItem('admin-roles', JSON.stringify(roles.value))
            localStorage.setItem('admin-permissions', JSON.stringify(permissions.value))
        }
    }

    const logout = async () => {
        try {
            await logoutApi()
        } finally {
            clearLocalState()
            const permissionStore = usePermissionStore()
            permissionStore.clearRoutes()
        }
    }

    return {
        // 🌟 核心修改：不再对外暴露 token 属性
        userInfo, roles, permissions, can, isSuperAdmin,
        login, fetchUserPerms, logout, clearLocalState,
        showReloginModal, silentLogin
    }
})