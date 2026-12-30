import { defineStore } from 'pinia';
import { loginApi, logoutApi } from '@/api/auth.ts';
import type { LoginDto, UserInfo } from '@/types/entity';
import {getUserInfoApi} from "@/api/user.ts";

export const useUserStore = defineStore('user', {
    state: () => ({
        // 🌟 修改 1：类型断言为 UserInfo | null，并处理初始值为 null 的情况
        userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null') as UserInfo | null,
        showLoginModal: false,
        showUserCenterModal: false
    }),

    getters: {
        // 🌟 修改 2：简化判断逻辑，直接判断是否存在对象即可
        isLoggedIn: (state) => !!state.userInfo && Object.keys(state.userInfo).length > 0
    },

    actions: {
        // 处理登录
        async login(loginForm: LoginDto) {
            try {
                const res = await loginApi(loginForm);
                // 后端安全改造后，这里只拿 userInfo
                const { userInfo } = res.data;

                // 1. 更新 Pinia 状态
                this.userInfo = userInfo;

                // 2. 持久化到 LocalStorage
                localStorage.setItem('userInfo', JSON.stringify(userInfo));

                return Promise.resolve(res);
            } catch (error) {
                return Promise.reject(error);
            }
        },
        async refreshUserInfo() {
            try {
                const res = await getUserInfoApi();
                this.userInfo = res.data;
                localStorage.setItem('userInfo', JSON.stringify(res.data));
            } catch (error) {
                console.error("刷新用户信息失败", error);
            }
        },
        // 处理登出
        async logout() {
            try {
                await logoutApi();
            } finally {
                // 🌟 修改 3：彻底清空为 null，这样 request.ts 里的赋值就不会报错了
                this.userInfo = null;
                localStorage.removeItem('userInfo');
            }
        }
    }
});