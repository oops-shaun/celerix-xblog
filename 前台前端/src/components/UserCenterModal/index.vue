<template>
  <n-modal
      v-model:show="userStore.showUserCenterModal"
      preset="card"
      title="个人中心"
      style="width: 500px; max-width: 90vw;"
      :bordered="false"
      size="huge"
      :segmented="{ content: 'soft', footer: 'soft' }"
      @after-leave="resetModals"
  >
    <n-tabs type="line" animated justify-content="space-evenly" @update:value="handleTabChange">

      <n-tab-pane name="info" tab="个人资料">
        <n-form ref="infoFormRef" :model="infoForm" :rules="infoRules" label-placement="left" label-width="80">

          <n-form-item :show-label="false" path="avatar" class="avatar-item">
            <div class="avatar-center-wrapper">
              <n-upload
                  accept="image/png, image/jpeg"
                  :show-file-list="false"
                  :custom-request="handleAvatarSelect"
              >
                <div class="avatar-circle">
                  <n-avatar
                      round
                      :size="100"
                      :src="localAvatarPreview || infoForm.avatar"
                      class="user-avatar"
                  />
                  <div class="avatar-hover-mask">更换头像</div>
                </div>
              </n-upload>
              <div class="upload-hint-text">
                点击头像可重新上传，支持 jpg、png 格式
              </div>
            </div>
          </n-form-item>

          <n-form-item label="昵称" path="nickName">
            <n-input v-model:value="infoForm.nickName" placeholder="请输入昵称" clearable />
          </n-form-item>

          <n-form-item label="性别" path="sex">
            <n-radio-group v-model:value="infoForm.sex" name="sexGroup">
              <n-space>
                <n-radio value="0">男</n-radio>
                <n-radio value="1">女</n-radio>
                <n-radio value="2">保密</n-radio>
              </n-space>
            </n-radio-group>
          </n-form-item>

          <n-form-item label="手机号" path="phonenumber">
            <n-input v-model:value="infoForm.phonenumber" placeholder="请输入手机号" clearable />
          </n-form-item>

          <n-form-item label="邮箱" path="email">
            <n-input v-model:value="infoForm.email" placeholder="请输入邮箱" clearable />
          </n-form-item>

          <n-form-item label="安全验证" :show-feedback="false">
            <SliderCaptcha ref="infoCaptchaRef" v-model="isInfoCaptchaPassed" />
          </n-form-item>

          <div class="center-btn-box">
            <n-button
                type="primary"
                class="save-info-btn"
                :loading="infoLoading"
                :disabled="!isInfoCaptchaPassed"
                @click="submitInfoUpdate"
            >
              保存资料
            </n-button>
          </div>
        </n-form>
      </n-tab-pane>

      <n-tab-pane name="password" tab="修改密码">
        <n-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-placement="left" label-width="80">

          <n-form-item label="原密码" path="oldPassword">
            <n-input
                v-model:value="pwdForm.oldPassword"
                type="password"
                show-password-on="click"
                placeholder="请输入原密码"
                clearable
                @copy.prevent
                @paste.prevent
            />
          </n-form-item>

          <n-form-item label="新密码" path="newPassword">
            <n-input
                v-model:value="pwdForm.newPassword"
                type="password"
                show-password-on="click"
                placeholder="不少于6位"
                clearable
                @copy.prevent
                @paste.prevent
            />
          </n-form-item>

          <n-form-item label="确认密码" path="confirmPassword">
            <n-input
                v-model:value="pwdForm.confirmPassword"
                type="password"
                show-password-on="click"
                placeholder="请再次输入新密码"
                clearable
                @copy.prevent
                @paste.prevent
            />
          </n-form-item>

          <n-form-item label="安全验证" :show-feedback="false">
            <SliderCaptcha ref="pwdCaptchaRef" v-model="isPwdCaptchaPassed" />
          </n-form-item>

          <div class="center-btn-box">
            <n-button
                type="error"
                class="pwd-submit-btn"
                :loading="pwdLoading"
                :disabled="!isPwdCaptchaPassed"
                @click="submitPwdUpdate"
            >
              确认修改并重新登录
            </n-button>
          </div>

        </n-form>
      </n-tab-pane>

    </n-tabs>
  </n-modal>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from 'vue';
import { useMessage, type FormInst, type FormRules, type UploadCustomRequestOptions } from 'naive-ui';
import { useUserStore } from '@/stores/user';
import { updateUserInfoApi, updatePasswordApi, uploadAvatarApi } from '@/api/user';
import SliderCaptcha from '@/components/SliderCaptcha/index.vue';

const userStore = useUserStore();
const message = useMessage();

const infoCaptchaRef = ref<InstanceType<typeof SliderCaptcha> | null>(null);
const pwdCaptchaRef = ref<InstanceType<typeof SliderCaptcha> | null>(null);
const isInfoCaptchaPassed = ref(false);
const isPwdCaptchaPassed = ref(false);

const localAvatarPreview = ref('');
const pendingAvatarFile = ref<File | null>(null);

const resetModals = () => {
  isInfoCaptchaPassed.value = false;
  isPwdCaptchaPassed.value = false;
  infoCaptchaRef.value?.reset();
  pwdCaptchaRef.value?.reset();
  pwdForm.oldPassword = '';
  pwdForm.newPassword = '';
  pwdForm.confirmPassword = '';
  if (localAvatarPreview.value) {
    URL.revokeObjectURL(localAvatarPreview.value);
    localAvatarPreview.value = '';
  }
  pendingAvatarFile.value = null;
};

const handleTabChange = () => {
  resetModals();
};

const infoFormRef = ref<FormInst | null>(null);
const infoLoading = ref(false);
const infoForm = reactive({
  nickName: '',
  avatar: '',
  sex: '2',
  email: '',
  phonenumber: ''
});

watch(() => userStore.showUserCenterModal, (newVal) => {
  if (newVal && userStore.userInfo) {
    const u = userStore.userInfo;
    infoForm.nickName = u.nickName || '';
    infoForm.avatar = u.avatar || '';
    infoForm.sex = u.sex || '2';
    infoForm.email = u.email || '';
    infoForm.phonenumber = u.phonenumber || '';
  }
});

const infoRules: FormRules = {
  nickName: { required: true, message: '昵称不能为空', trigger: 'blur' },
  email: {
    trigger: ['blur', 'input'],
    validator: (rule, value) => {
      if (!value) return true;
      return /^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)+$/.test(value) || new Error('请输入正确的邮箱地址');
    }
  },
  phonenumber: {
    trigger: ['blur', 'input'],
    validator: (rule, value) => {
      if (!value) return true;
      return /^1[3-9]\d{9}$/.test(value) || new Error('请输入正确的手机号');
    }
  }
};

const handleAvatarSelect = ({ file, onFinish }: UploadCustomRequestOptions) => {
  if (!file.file) return;
  const isImg = ['image/jpeg', 'image/png'].includes(file.file.type);
  if (!isImg) {
    message.error('仅支持 JPG/PNG 格式');
    return;
  }
  if (localAvatarPreview.value) URL.revokeObjectURL(localAvatarPreview.value);
  pendingAvatarFile.value = file.file;
  localAvatarPreview.value = URL.createObjectURL(file.file);
  onFinish();
};

const submitInfoUpdate = () => {
  infoFormRef.value?.validate(async (errors) => {
    if (!errors) {
      infoLoading.value = true;
      try {
        if (pendingAvatarFile.value) {
          const formData = new FormData();
          formData.append('avatar', pendingAvatarFile.value);
          const uploadRes = await uploadAvatarApi(formData);
          if (uploadRes.code === 200) {
            infoForm.avatar = uploadRes.data;
          } else {
            throw new Error('头像上传失败');
          }
        }
        await updateUserInfoApi(infoForm);
        message.success('资料修改成功！');
        await userStore.refreshUserInfo();
        userStore.showUserCenterModal = false;
      } catch (error: any) {
        message.error(error.message || '操作失败');
        infoCaptchaRef.value?.reset();
      } finally {
        infoLoading.value = false;
      }
    } else {
      message.warning('请检查输入的信息格式是否有误');
      infoCaptchaRef.value?.reset();
    }
  });
};

const pwdFormRef = ref<FormInst | null>(null);
const pwdLoading = ref(false);
const pwdForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
});

const validateConfirmPassword = (rule: any, value: string) => {
  return value === pwdForm.newPassword;
};

const pwdRules: FormRules = {
  oldPassword: { required: true, message: '请输入原密码', trigger: 'blur' },
  newPassword: { required: true, min: 6, message: '新密码不能少于6位', trigger: 'blur' },
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, message: '两次输入的密码不一致', trigger: 'blur' }
  ]
};

/**
 * 【修改点】消除 401 弹窗逻辑
 */
const submitPwdUpdate = () => {
  pwdFormRef.value?.validate(async (errors) => {
    if (!errors) {
      pwdLoading.value = true;
      try {
        await updatePasswordApi({
          oldPassword: pwdForm.oldPassword,
          newPassword: pwdForm.newPassword
        });

        // 1. 成功提示
        message.success('密码修改成功，请重新登录');

        // 2. 立即关闭弹窗
        userStore.showUserCenterModal = false;

        // 3. 【核心修复】为了不弹出“认证失败”，不要调用 userStore.logout()。
        // 因为 logout() 会发请求给后端，后端检测到密码已改 Token 失效会报 401。
        // 我们直接清理本地状态并唤起登录框。
        localStorage.removeItem('token');
        userStore.userInfo = null;

        // 4. 唤起登录弹窗
        userStore.showLoginModal = true;

      } catch (error) {
        pwdCaptchaRef.value?.reset();
      } finally {
        pwdLoading.value = false;
      }
    }
  });
};
</script>

<style scoped>
  /* ================== 头像区域绝对居中 ================== */
.avatar-item :deep(.n-form-item-blank),
.avatar-item :deep(.n-form-item-blank__content) {
  width: 100%;
  display: flex;
  justify-content: center;
  margin-left: 0 !important;
}

/* ================== 头像容器 ================== */
.avatar-center-wrapper {
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-bottom: 10px;
}

/* ================== 头像圆框 ================== */
.avatar-circle {
  position: relative;
  width: 100px;
  height: 100px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid var(--n-border-color);
  transition:
      border-color 0.3s ease,
      transform 0.3s ease;
}

/* hover 效果 */
.avatar-circle:hover {
  border-color: var(--n-primary-color);
  transform: scale(1.03);
}

/* ================== Avatar ================== */
.user-avatar {
  width: 100%;
  height: 100%;
}

/* ================== hover 遮罩 ================== */
.avatar-hover-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;

  display: flex;
  align-items: center;
  justify-content: center;

  opacity: 0;
  transition: opacity 0.3s ease;

  font-size: 13px;
  font-weight: 500;
  user-select: none;
}

/* hover 显示遮罩 */
.avatar-circle:hover .avatar-hover-mask {
  opacity: 1;
}

/* ================== 上传提示 ================== */
.upload-hint-text {
  margin-top: 12px;
  font-size: 13px;
  color: #d03050;
  white-space: nowrap;
  text-align: center;
}

@media (max-width: 480px) {
  .upload-hint-text {
    white-space: normal;
    font-size: 11px;
  }
  .save-info-btn {
    width: 140px;
  }
  .pwd-submit-btn {
    width: 160px;
  }
}

/* ================== 按钮区域 ================== */
.center-btn-box {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

/* ================== 按钮样式 ================== */
.save-info-btn {
  width: 160px;
  height: 40px;
}

.pwd-submit-btn {
  width: 200px;
  height: 40px;
}

/* ================== 表单间距 ================== */
:deep(.n-form-item) {
  margin-bottom: 8px;
}

/* ================== 上传组件居中修复 ================== */
.avatar-item :deep(.n-upload) {
  display: flex;
  justify-content: center;
  width: 100%;
}
</style>