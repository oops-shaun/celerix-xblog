<template>
  <n-modal
      v-model:show="userStore.showLoginModal"
      class="login-modal widget-card"
      :class="{ 'is-dark': themeStore.isDark }"
      preset="card"
      :bordered="false"
      size="huge"
      style="width: 420px; max-width: 90vw; border-radius: 16px;"
      :mask-closable="!loading"
  >
    <div class="modal-header-logo">
      <span class="logo-text">{{siteStore.siteInfo.siteName}}</span>
    </div>

    <n-tabs
        class="custom-tabs"
        default-value="login"
        size="large"
        justify-content="space-evenly"
        @update:value="handleTabChange"
    >
      <!-- ================= 登录表单 ================= -->
      <n-tab-pane name="login" tab="账号登录">
        <n-form ref="loginFormRef" :model="loginModel" :rules="loginRules" class="auth-form" size="large">
          <n-form-item path="userName" label="用户名">
            <n-input v-model:value="loginModel.userName" placeholder="请输入用户名" clearable>
              <template #prefix><n-icon><PersonOutline /></n-icon></template>
            </n-input>
          </n-form-item>
          <n-form-item path="passWord" label="密码">
            <n-input v-model:value="loginModel.passWord" type="password" show-password-on="click" placeholder="请输入密码">
              <template #prefix><n-icon><LockClosedOutline /></n-icon></template>
            </n-input>
          </n-form-item>
          <n-form-item path="captcha">
            <SliderCaptcha ref="loginCaptchaRef" v-model="loginModel.captcha" />
          </n-form-item>
          <n-button
              type="primary"
              block
              round
              size="large"
              :loading="loading"
              class="submit-btn"
              @click="handleLogin"
          >
            登 录
          </n-button>
        </n-form>
      </n-tab-pane>

      <!-- ================= 注册表单 ================= -->
      <n-tab-pane v-if="true" name="register" tab="立即注册">
        <n-form ref="registerFormRef" :model="registerModel" :rules="registerRules" class="auth-form" size="large">
          <n-form-item path="userName" label="用户名">
            <n-input v-model:value="registerModel.userName" placeholder="设置用户名 (4-20个字符)" clearable>
              <template #prefix><n-icon><PersonOutline /></n-icon></template>
            </n-input>
          </n-form-item>
          <n-form-item path="passWord" label="密码">
            <n-input v-model:value="registerModel.passWord" type="password" show-password-on="click" placeholder="设置密码 (最少6位)">
              <template #prefix><n-icon><LockClosedOutline /></n-icon></template>
            </n-input>
          </n-form-item>
          <n-form-item path="confirmPassword" label="确认密码">
            <n-input v-model:value="registerModel.confirmPassword" type="password" show-password-on="click" placeholder="请再次输入密码">
              <template #prefix><n-icon><ShieldCheckmarkOutline /></n-icon></template>
            </n-input>
          </n-form-item>
          <n-form-item path="captcha">
            <SliderCaptcha ref="registerCaptchaRef" v-model="registerModel.captcha" />
          </n-form-item>
          <n-button
              type="primary"
              block
              round
              size="large"
              :loading="loading"
              class="submit-btn"
              @click="handleRegister"
          >
            注册并登录
          </n-button>
        </n-form>
      </n-tab-pane>
    </n-tabs>
  </n-modal>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue'
import { useMessage, type FormInst, type FormRules } from 'naive-ui'
import { PersonOutline, LockClosedOutline, ShieldCheckmarkOutline } from '@vicons/ionicons5'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/modules/theme'
import SliderCaptcha from '@/components/SliderCaptcha/index.vue'
import { registerApi } from '@/api/auth'
import {useSiteStore} from "@/stores/modules/site.ts";

const userStore = useUserStore()
const themeStore = useThemeStore()
const siteStore = useSiteStore()
const message = useMessage()

const loading = ref(false)

// 引用
const loginFormRef = ref<FormInst | null>(null)
const registerFormRef = ref<FormInst | null>(null)
const loginCaptchaRef = ref<any>(null)
const registerCaptchaRef = ref<any>(null)

// 数据模型 (严格对齐后端 DTO: userName, passWord)
const loginModel = reactive({ userName: '', passWord: '', captcha: false })
const registerModel = reactive({ userName: '', passWord: '', confirmPassword: '', captcha: false })

// 验证规则 (严格对齐后端校验注解 @Size(min = 6, max = 20))
const loginRules: FormRules = {
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '用户名长度错误', trigger: 'blur' }
  ],
  passWord: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  captcha: [{ validator: (rule, value) => value, message: '请完成滑块验证', trigger: 'change' }]
}

const registerRules: FormRules = {
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '长度在 4 到 20 个字符', trigger: 'blur' }
  ],
  passWord: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能小于 6 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: (rule, value) => value === registerModel.passWord, message: '两次输入的密码不一致', trigger: 'blur' }
  ],
  captcha: [{ validator: (rule, value) => value, message: '请完成滑块验证', trigger: 'change' }]
}

// 切换 Tab 时重置滑块和表单
const handleTabChange = () => {
  loginFormRef.value?.restoreValidation()
  registerFormRef.value?.restoreValidation()
  loginModel.captcha = false
  registerModel.captcha = false
  loginCaptchaRef.value?.reset()
  registerCaptchaRef.value?.reset()
}

// 登录逻辑
const handleLogin = () => {
  loginFormRef.value?.validate(async (errors) => {
    if (!errors) {
      loading.value = true
      try {
        await userStore.login({ userName: loginModel.userName, passWord: loginModel.passWord })
        message.success('登录成功，欢迎回来！')
        userStore.showLoginModal = false
      } catch (err: any) {
        loginCaptchaRef.value?.reset() // 失败重置滑块
      } finally {
        loading.value = false
      }
    }
  })
}

// 注册逻辑
const handleRegister = () => {
  registerFormRef.value?.validate(async (errors) => {
    if (!errors) {
      loading.value = true
      try {
        await registerApi({ userName: registerModel.userName, passWord: registerModel.passWord })
        message.success('注册成功，正在为您自动登录...')
        await userStore.login({ userName: registerModel.userName, passWord: registerModel.passWord })
        userStore.showLoginModal = false
      } catch (err: any) {
        registerCaptchaRef.value?.reset()
      } finally {
        loading.value = false
      }
    }
  })
}

// 监听弹窗状态，当弹窗关闭时，彻底清空遗留数据
watch(() => userStore.showLoginModal, (newVal) => {
  if (!newVal) {
    // 延迟一点执行，等关窗动画结束，避免用户看到数据瞬间消失
    setTimeout(() => {
      // 清空登录表单
      loginModel.userName = ''
      loginModel.passWord = ''
      loginModel.captcha = false

      // 清空注册表单
      registerModel.userName = ''
      registerModel.passWord = ''
      registerModel.confirmPassword = ''
      registerModel.captcha = false

      // 重置滑块状态
      loginCaptchaRef.value?.reset()
      registerCaptchaRef.value?.reset()

      // 清理校验红字提示
      loginFormRef.value?.restoreValidation()
      registerFormRef.value?.restoreValidation()
    }, 300)
  }
})
</script>

<style scoped>
.login-modal {
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.15) !important;
}
.login-modal.is-dark {
  box-shadow: 0 12px 48px rgba(0, 0, 0, 0.5) !important;
  border: 1px solid var(--n-border-color);
}
.modal-header-logo {
  text-align: center;
  margin-bottom: 10px;
}
.logo-text {
  font-size: 26px;
  font-weight: 800;
  color: v-bind('themeStore.primaryColor');
  letter-spacing: 1px;
}
.auth-form {
  margin-top: 20px;
  padding: 0 10px;
}
.submit-btn {
  margin-top: 12px;
  font-weight: 600;
  letter-spacing: 2px;
  transition: transform 0.2s, box-shadow 0.2s;
}
.submit-btn:not(:disabled):hover {
  transform: translateY(-2px);
  box-shadow: 0 6px 16px v-bind('themeStore.primaryColor + "50"');
}

@media (max-width: 480px) {
  .logo-text {
    font-size: 22px;
  }
  .auth-form {
    padding: 0 4px;
    margin-top: 12px;
  }
}
</style>