<template>
  <div class="login-container">
    <div class="bg-geometry bg-circle-1"></div>
    <div class="bg-geometry bg-circle-2"></div>

    <n-card class="login-card" :bordered="false">
      <div class="login-header">
        <h2 class="title">登录</h2>
        <p class="desc">CeleriX's Blog 后台管理系统</p>
      </div>

      <n-form ref="formRef" :model="formModel" :rules="rules" size="large">
        <n-form-item path="userName" label="账号">
          <n-input v-model:value="formModel.userName" placeholder="请输入管理员账号" @keydown.enter="handleLogin">
            <template #prefix>
              <n-icon :component="PersonOutline" />
            </template>
          </n-input>
        </n-form-item>

        <n-form-item path="passWord" label="密码">
          <n-input
              v-model:value="formModel.passWord"
              type="password"
              show-password-on="click"
              placeholder="请输入管理员密码"
              @keydown.enter="handleLogin"
          >
            <template #prefix>
              <n-icon :component="LockClosedOutline" />
            </template>
          </n-input>
        </n-form-item>
      </n-form>

      <n-button
          type="primary"
          size="large"
          block
          :loading="loading"
          @click="handleLogin"
          class="submit-btn"
      >
        登 录
      </n-button>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage, type FormInst } from 'naive-ui'
import { PersonOutline, LockClosedOutline } from '@vicons/ionicons5'
import { useUserStore } from '@/stores/modules/user'

const router = useRouter()
const message = useMessage()
const userStore = useUserStore()

const formRef = ref<FormInst | null>(null)
const loading = ref(false)

const formModel = ref({
  userName: '',
  passWord: ''
})

const rules = {
  userName: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '长度在 4 到 20 个字符', trigger: 'blur' }
  ],
  passWord: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能小于 6 位', trigger: 'blur' }
  ],
}

const handleLogin = async (e?: KeyboardEvent | MouseEvent) => {
  e?.preventDefault()

  try {
    await formRef.value?.validate()
  } catch (errors) {
    return
  }

  loading.value = true
  try {
    await userStore.login(formModel.value)
    message.success('登录成功，欢迎回来~')
    router.push('/')
  } catch (err: any) {
    message.error(err.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  position: relative;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--n-color-modal);
  overflow: hidden;
  z-index: 1;
  /* 🌟 核心修改 1：增加左右安全内边距，防止手机端卡片贴边 */
  padding: 0 16px;
  box-sizing: border-box;
}

.bg-geometry {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  z-index: -1;
  opacity: 0.5;
}
.bg-circle-1 {
  width: 400px;
  height: 400px;
  background: #2c3e50;
  top: -100px;
  left: -100px;
}
.bg-circle-2 {
  width: 500px;
  height: 500px;
  background: #34495e;
  bottom: -150px;
  right: -100px;
}

html.dark .bg-circle-1 {
  background: #1a252f;
}
html.dark .bg-circle-2 {
  background: #11181f;
}

.login-card {
  /* 🌟 核心修改 2：采用百分比宽度配合 max-width 实现自适应缩放 */
  width: 100%;
  max-width: 420px;
  border-radius: 12px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.08);
  background: var(--n-card-color);
  border: 1px solid var(--n-border-color);
}
html.dark .login-card {
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.4);
}

.login-header {
  text-align: center;
  margin-bottom: 36px;
}

.title {
  margin: 0;
  font-size: 26px;
  font-weight: 600;
  color: var(--n-text-color);
  letter-spacing: 1px;
}

.desc {
  margin: 8px 0 0;
  font-size: 14px;
  color: var(--n-text-color-3);
}

.submit-btn {
  margin-top: 16px;
  border-radius: 6px;
}
</style>