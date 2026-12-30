// src/api/request.ts
import axios from 'axios'
import { useUserStore } from '@/stores/modules/user'
import { usePermissionStore } from '@/stores/modules/permission'
import { createDiscreteApi } from 'naive-ui'

// 🌟 核心：引入 loadingBar 实现请求进度感知
const { message, loadingBar } = createDiscreteApi(['message', 'loadingBar'])

const request = axios.create({
    baseURL: '/prod-api',
    timeout: 30000,
    // 🌟 核心修改：允许跨域请求携带 HttpOnly Cookie
    withCredentials: true
})

// ================= 请求拦截器 =================
request.interceptors.request.use(
    (config) => {
        // 🌟 发起请求时开启加载条
        loadingBar.start()

        // 🌟 核心修改：已经删除了手动从 store 获取 token 并插入 config.headers 的代码
        // 现在全权交由浏览器自动在请求头中附带 HttpOnly Cookie

        return config
    },
    (error) => {
        loadingBar.error()
        return Promise.reject(error)
    }
)

// ================= 响应拦截器 =================
request.interceptors.response.use(
    (response) => {
        // 🌟 请求成功，关闭加载条
        loadingBar.finish()

        const res = response.data

        // 🌟 401 拦截：仅当路由已生成（非首次认证流程）时才弹出续期弹窗
        // 首次登录/刷新时的 401 由路由守卫统一跳转 /login，不应弹窗
        if (res.code === 401) {
            const permissionStore = usePermissionStore()
            if (permissionStore.isRoutesGenerated) {
                const userStore = useUserStore()
                if (!userStore.showReloginModal) {
                    message.warning('登录状态已过期，请验证身份以继续操作')
                    userStore.showReloginModal = true
                }
            }
            return Promise.reject({ isSilent: true, msg: '认证失败，需续期' })
        }

        if (res.code !== 200) {
            message.error(res.msg || '操作失败')
            return Promise.reject(new Error(res.msg || 'Error'))
        }

        return res
    },
    (error) => {
        // 🌟 网络或 HTTP 错误，加载条变红
        loadingBar.error()

        if (error.response && error.response.status === 401) {
            const permissionStore = usePermissionStore()
            if (permissionStore.isRoutesGenerated) {
                const userStore = useUserStore()
                if (!userStore.showReloginModal) {
                    message.warning('登录状态已过期，请验证身份以继续操作')
                    userStore.showReloginModal = true
                }
            }
            return Promise.reject({ isSilent: true, msg: '认证失效' })
        }

        message.error(error.response?.data?.msg || error.message || '网络请求错误，请稍后再试')
        return Promise.reject(error)
    }
)

export default request