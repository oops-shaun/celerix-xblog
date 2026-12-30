import axios from 'axios';
import type { AxiosInstance, InternalAxiosRequestConfig, AxiosResponse } from 'axios';
import { createDiscreteApi } from 'naive-ui';

// 采用最稳妥的独立离散 API，不依赖组件 setup 上下文，防止 Pinia 未初始化报错
const { message } = createDiscreteApi(['message']);

const request: AxiosInstance = axios.create({
    baseURL: '/api',
    timeout: 10000,
    headers: {
        'Content-Type': 'application/json;charset=utf-8'
    },
    // 🌟 允许跨域携带 HttpOnly Cookie
    withCredentials: true
});

// 请求拦截器
request.interceptors.request.use(
    (config: InternalAxiosRequestConfig) => {
        // 无需手动塞 Token，浏览器会根据 withCredentials 自动发送 Cookie
        return config;
    },
    (error: any) => {
        return Promise.reject(error);
    }
);

// 响应拦截器
request.interceptors.response.use(
    (response: AxiosResponse) => {
        const res = response.data;

        if (res.code !== 200) {
            const isSensitiveError = res.msg && (res.msg.includes('Exception') || res.msg.includes('SQL') || res.msg.length > 100);
            const safeMsg = isSensitiveError ? '系统内部异常，请联系管理员' : (res.msg || '系统未知错误');

            message.error(safeMsg);

            if (res.code === 401) {
                handleUnauthorized();
            }
            return Promise.reject(new Error(safeMsg));
        }

        return res;
    },
    (error: any) => {
        let errorMsg = '网络请求异常，请稍后重试';
        if (error.response && error.response.status) {
            switch (error.response.status) {
                case 500: errorMsg = '服务器内部错误，请联系管理员'; break;
                case 404: errorMsg = '请求的接口不存在'; break;
                case 403: errorMsg = '没有权限访问该资源'; break;
                case 401:
                    errorMsg = '登录已过期，请重新登录';
                    handleUnauthorized();
                    break;
            }
        } else if (error.message.includes('timeout')) {
            errorMsg = '网络请求超时';
        }

        message.error(errorMsg);
        return Promise.reject(error);
    }
);

/**
 * 🌟 专门处理 401 认证失效的逻辑
 */
const handleUnauthorized = () => {
    // 1. 清除本地失效的弱状态
    localStorage.removeItem('userInfo');

    // 2. 动态异步引入 store，绝对保证 Pinia 此时已经挂载完毕，防止白屏
    import('@/stores/user').then(({ useUserStore }) => {
        const userStore = useUserStore();
        userStore.userInfo = null;            // 同步清空内存状态
        userStore.showLoginModal = true;      // 🌟 唤起前台登录弹窗，而不是跳转 404 路由！
    }).catch(err => {
        console.error('动态加载 Store 失败', err);
    });
};

export default request;