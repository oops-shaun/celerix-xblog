<template>
  <div class="app-container">
    <n-spin :show="loading">
      <n-card :bordered="false" class="settings-card">
        <n-form
            ref="formRef"
            :disabled="!canEdit"
            :model="formModel"
            :rules="rules"
            label-placement="left"
            label-width="120px"
            require-mark-placement="right-hanging"
        >
          <!-- ========== 基本设置 ========== -->
          <n-h3 class="section-title">基本设置</n-h3>
          <n-grid :cols="2" :x-gap="24" responsive="screen">
            <n-grid-item span="2">
              <n-form-item label="站点名称" path="siteName">
                <n-input v-model:value="formModel.siteName" placeholder="请输入站点名称" clearable />
              </n-form-item>
            </n-grid-item>

            <n-grid-item>
              <n-form-item label="站点 Logo">
                <n-space vertical align="center" style="width: 100%">
                  <n-upload
                      action="#"
                      :custom-request="handleLogoSelect"
                      :before-upload="handleBeforeUpload"
                      :show-file-list="false"
                      accept="image/png, image/jpeg"
                  >
                    <div class="upload-wrapper">
                      <n-avatar
                          round
                          :size="80"
                          :src="localLogoPreview || formModel.siteLogo || defaultLogo"
                          :fallback-src="defaultLogo"
                      />
                      <div class="upload-mask">
                        <n-icon :component="CameraOutline" size="22" />
                      </div>
                    </div>
                  </n-upload>
                  <n-input
                      v-model:value="formModel.siteLogo"
                      placeholder="或直接输入 Logo URL"
                      size="small"
                      clearable
                  />
                  <n-text depth="3" style="font-size: 12px">建议正方形，PNG/JPG，小于 2MB</n-text>
                </n-space>
              </n-form-item>
            </n-grid-item>

            <n-grid-item>
              <n-form-item label="Favicon">
                <n-space vertical align="center" style="width: 100%">
                  <n-upload
                      action="#"
                      :custom-request="handleFaviconSelect"
                      :before-upload="handleBeforeUpload"
                      :show-file-list="false"
                      accept="image/png, image/jpeg"
                  >
                    <div class="upload-wrapper small">
                      <n-avatar
                          :size="48"
                          :src="localFaviconPreview || formModel.siteFavicon"
                      />
                      <div class="upload-mask">
                        <n-icon :component="CameraOutline" size="16" />
                      </div>
                    </div>
                  </n-upload>
                  <n-input
                      v-model:value="formModel.siteFavicon"
                      placeholder="或直接输入 Favicon URL"
                      size="small"
                      clearable
                  />
                  <n-text depth="3" style="font-size: 12px">建议 32x32，PNG/JPG</n-text>
                </n-space>
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <n-divider />

          <!-- ========== SEO 设置 ========== -->
          <n-h3 class="section-title">SEO 设置</n-h3>
          <n-grid :cols="1" :x-gap="24">
            <n-grid-item>
              <n-form-item label="站点描述" path="siteDescription">
                <n-input
                    v-model:value="formModel.siteDescription"
                    type="textarea"
                    :autosize="{ minRows: 2, maxRows: 4 }"
                    placeholder="用于 <meta name='description'>，建议不超过 200 字"
                    maxlength="500"
                    show-count
                    clearable
                />
              </n-form-item>
            </n-grid-item>
            <n-grid-item>
              <n-form-item label="SEO 关键词">
                <n-input
                    v-model:value="formModel.siteKeywords"
                    placeholder="多个关键词用英文逗号分隔，如：技术博客,Java,Spring Boot"
                    clearable
                />
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <n-divider />

          <!-- ========== 作者信息 ========== -->
          <n-h3 class="section-title">作者信息</n-h3>
          <n-grid :cols="2" :x-gap="24" responsive="screen">
            <n-grid-item>
              <n-form-item label="作者名称">
                <n-input v-model:value="formModel.authorName" placeholder="文章署名及 JSON-LD" clearable />
              </n-form-item>
            </n-grid-item>
            <n-grid-item span="2">
              <n-form-item label="作者简介">
                <n-input
                    v-model:value="formModel.authorIntro"
                    type="textarea"
                    :autosize="{ minRows: 2, maxRows: 5 }"
                    placeholder="关于作者，可展示在侧边栏或关于页面"
                    maxlength="1000"
                    show-count
                    clearable
                />
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <n-divider />

          <!-- ========== 备案与版权 ========== -->
          <n-h3 class="section-title">备案与版权</n-h3>
          <n-grid :cols="2" :x-gap="24" responsive="screen">
            <n-grid-item>
              <n-form-item label="ICP备案号">
                <n-input v-model:value="formModel.icpNumber" placeholder="如：蜀ICP备XXXXXXXX号" clearable />
              </n-form-item>
            </n-grid-item>
            <n-grid-item span="2">
              <n-form-item label="Footer版权">
                <n-input
                    v-model:value="formModel.footerText"
                    placeholder="如：©2024 CeleriX. All Rights Reserved."
                    clearable
                />
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <n-divider />

          <!-- ========== 社交链接 ========== -->
          <n-h3 class="section-title">社交链接</n-h3>
          <n-grid :cols="1" :x-gap="24">
            <n-grid-item>
              <n-form-item label="GitHub">
                <n-input v-model:value="formModel.githubUrl" placeholder="https://github.com/your-username" clearable />
              </n-form-item>
            </n-grid-item>
            <n-grid-item>
              <n-form-item label="其他链接">
                <n-input
                    v-model:value="formModel.extraSocial"
                    type="textarea"
                    :autosize="{ minRows: 2, maxRows: 4 }"
                    placeholder='JSON 格式，如：{"微博":"https://weibo.com/xxx","知乎":"https://zhihu.com/people/xxx"}'
                    clearable
                />
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <template v-if="isSuperAdmin">
            <n-divider />

            <!-- ========== 图片域名设置 ========== -->
            <n-h3 class="section-title">图片域名设置</n-h3>
            <n-grid :cols="1" :x-gap="24">
              <n-grid-item>
                <n-form-item label="图片域名">
                  <n-space vertical style="width: 100%">
                    <n-input
                        v-model:value="formModel.imageDomain"
                        placeholder="如：oss.example.com"
                        clearable
                    />
                    <n-text depth="3" style="font-size: 12px">填写已绑定存储桶的域名，更新后新上传和已有图片统一使用 HTTPS。</n-text>
                  </n-space>
                </n-form-item>
              </n-grid-item>
            </n-grid>
            <div class="form-footer">
              <n-button
                  type="warning"
                  size="large"
                  :loading="updatingImage"
                  @click="handleUpdateImageDomain"
              >
                一键更新所有图片链接
              </n-button>
            </div>
          </template>

          <!-- ========== 提交按钮 ========== -->
          <n-divider />
          <div class="form-footer" v-if="canEdit">
            <n-button
                type="primary"
                size="large"
                :loading="saving"
                @click="handleSave"
            >
              保存设置
            </n-button>
          </div>
          <n-alert v-else type="info" class="perm-alert">
            您当前只有查看权限，如需修改请联系超级管理员
          </n-alert>
        </n-form>
      </n-card>
    </n-spin>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage, useDialog, type FormInst, type FormRules, type UploadCustomRequestOptions, type UploadFileInfo } from 'naive-ui'
import { CameraOutline } from '@vicons/ionicons5'
import { useUserStore } from '@/stores/modules/user'
import { getSiteConfigApi, updateSiteConfigApi, updateImageDomainApi, uploadSiteLogoApi, uploadSiteFaviconApi, type SiteConfig } from '@/api/site'

const router = useRouter()
const message = useMessage()
const dialog = useDialog()
const userStore = useUserStore()
const formRef = ref<FormInst | null>(null)
const loading = ref(false)
const saving = ref(false)
const updatingImage = ref(false)
const hasAccess = ref(false)

const isSuperAdmin = computed(() => userStore.isSuperAdmin)
const canEdit = computed(() => userStore.can('system:settings:edit'))

if (!canEdit.value && !userStore.can('system:settings:query')) {
  message.error('您没有访问站点设置的权限')
  router.replace('/dashboard')
} else {
  hasAccess.value = true
}

const defaultLogo = 'data:image/svg+xml;base64,PHN2ZyB3aWR0aD0iODAiIGhlaWdodD0iODAiIHhtbG5zPSJodHRwOi8vd3d3LnczLm9yZy8yMDAwL3N2ZyI+PGRlZnM+PGxpbmVhckdyYWRpZW50IGlkPSJnIiB4MT0iMCUiIHkxPSIwJSIgeDI9IjEwMCUiIHkyPSIxMDAlIj48c3RvcCBvZmZzZXQ9IjAlIiBzdG9wLWNvbG9yPSIjMjA4MGYwIi8+PHN0b3Agb2Zmc2V0PSIxMDAlIiBzdG9wLWNvbG9yPSIjMThhMDU4Ii8+PC9saW5lYXJHcmFkaWVudD48L2RlZnM+PHJlY3Qgd2lkdGg9IjgwIiBoZWlnaHQ9IjgwIiByeD0iNDAiIGZpbGw9InVybCgjZykiLz48dGV4dCB4PSI0MCIgeT0iNTIiIGZvbnQtZmFtaWx5PSJzYW5zLXNlcmlmIiBmb250LXNpemU9IjI4IiBmaWxsPSIjZmZmIiB0ZXh0LWFuY2hvcj0ibWlkZGxlIiBmb250LXdlaWdodD0iYm9sZCI+QzwvdGV4dD48L3N2Zz4='

const localLogoPreview = ref('')
const localFaviconPreview = ref('')
const pendingLogoFile = ref<File | null>(null)
const pendingFaviconFile = ref<File | null>(null)

const initForm = (): SiteConfig => ({
  siteName: '',
  siteLogo: '',
  siteFavicon: '',
  siteDescription: '',
  siteKeywords: '',
  authorName: '',
  authorIntro: '',
  icpNumber: '',
  footerText: '',
  githubUrl: '',
  extraSocial: '',
  imageDomain: '',
})

const formModel = reactive<SiteConfig>(initForm())

const rules: FormRules = {
  siteName: { required: true, message: '站点名称不能为空', trigger: 'blur' },
}

const handleBeforeUpload = (data: { file: UploadFileInfo }) => {
  const file = data.file.file
  if (!file) return false
  const isImg = ['image/jpeg', 'image/png'].includes(file.type)
  if (!isImg) {
    message.error('仅支持 JPG/PNG 格式')
    return false
  }
  if (file.size / 1024 / 1024 > 2) {
    message.error('文件不能超过 2MB')
    return false
  }
  return true
}

const handleLogoSelect = ({ file, onFinish }: UploadCustomRequestOptions) => {
  if (!file.file) return
  if (localLogoPreview.value) URL.revokeObjectURL(localLogoPreview.value)
  pendingLogoFile.value = file.file
  localLogoPreview.value = URL.createObjectURL(file.file)
  onFinish()
}

const handleFaviconSelect = ({ file, onFinish }: UploadCustomRequestOptions) => {
  if (!file.file) return
  if (localFaviconPreview.value) URL.revokeObjectURL(localFaviconPreview.value)
  pendingFaviconFile.value = file.file
  localFaviconPreview.value = URL.createObjectURL(file.file)
  onFinish()
}

const fetchConfig = async () => {
  if (!hasAccess.value) return
  loading.value = true
  try {
    const res = await getSiteConfigApi()
    if (res.code === 200 && res.data) {
      Object.assign(formModel, initForm(), res.data)
    }
  } catch (err) {
    message.error('获取站点配置失败，请检查网络或刷新重试')
  } finally {
    loading.value = false
  }
}

const handleSave = () => {
  formRef.value?.validate(async (errors) => {
    if (errors) return
    saving.value = true
    try {
      if (pendingLogoFile.value) {
        const fd = new FormData()
        fd.append('file', pendingLogoFile.value)
        const uploadRes = await uploadSiteLogoApi(fd)
        if (uploadRes.code === 200) {
          formModel.siteLogo = uploadRes.data
          if (localLogoPreview.value) URL.revokeObjectURL(localLogoPreview.value)
          localLogoPreview.value = ''
          pendingLogoFile.value = null
        }
      }
      if (pendingFaviconFile.value) {
        const fd = new FormData()
        fd.append('file', pendingFaviconFile.value)
        const uploadRes = await uploadSiteFaviconApi(fd)
        if (uploadRes.code === 200) {
          formModel.siteFavicon = uploadRes.data
          if (localFaviconPreview.value) URL.revokeObjectURL(localFaviconPreview.value)
          localFaviconPreview.value = ''
          pendingFaviconFile.value = null
        }
      }
      const res = await updateSiteConfigApi(formModel)
      if (res.code === 200) {
        message.success('站点设置保存成功，即将返回工作台')
        setTimeout(() => router.push({ name: 'Dashboard' }), 800)
      }
    } catch (err) {
      console.error('保存失败:', err)
    } finally {
      saving.value = false
    }
  })
}

const handleUpdateImageDomain = () => {
  const newDomain = (formModel.imageDomain || '').trim()
  if (!newDomain) {
    message.error('请先填写图片域名')
    return
  }
  dialog.warning({
    title: '确认更新',
    content: `将切换上传地址，并把本站图片链接的域名批量替换为「${newDomain}」，此操作不可回退，确认继续？`,
    positiveText: '确认更新',
    negativeText: '取消',
    onPositiveClick: async () => {
      updatingImage.value = true
      try {
        const res = await updateImageDomainApi(newDomain)
        if (res.code === 200) {
          message.success(`已更新 ${res.data ?? 0} 条含图片的记录`)
          await fetchConfig()
        }
      } catch (err) {
        console.error('更新图片域名失败:', err)
      } finally {
        updatingImage.value = false
      }
    }
  })
}

onMounted(fetchConfig)
</script>

<style scoped>
.app-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.settings-card {
  border-radius: 12px;
  border: 1px solid var(--n-border-color);
  background: var(--n-card-color);
}

.section-title {
  margin: 0 0 16px 0;
  font-size: 16px;
  font-weight: 600;
}

.upload-wrapper {
  position: relative;
  width: 80px;
  height: 80px;
  border-radius: 50%;
  overflow: hidden;
  cursor: pointer;
  border: 2px solid var(--n-border-color);
  transition: border-color 0.3s;
}

.upload-wrapper.small {
  width: 48px;
  height: 48px;
  border-radius: 6px;
}

.upload-wrapper:hover {
  border-color: var(--n-primary-color);
}

.upload-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  opacity: 0;
  transition: opacity 0.3s;
}

.upload-wrapper:hover .upload-mask {
  opacity: 1;
}

.form-footer {
  display: flex;
  justify-content: center;
}

.perm-alert {
  margin-top: 8px;
}

@media (max-width: 600px) {
  .section-title {
    font-size: 15px;
  }
}
</style>
