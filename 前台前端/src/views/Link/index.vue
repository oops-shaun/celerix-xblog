<template>
  <div class="link-page">
    <!-- ================= 顶部路径/介绍卡片 ================= -->
    <!-- 关键修复：显式设置较低的 z-index -->
    <n-card class="widget-card path-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false">
      <div class="header-row">
        <div class="path-content">
          <n-icon :color="themeStore.primaryColor" size="24">
            <LinkOutline/>
          </n-icon>
          <span class="path-text">友情链接</span>
        </div>
        <!-- 申请按钮 -->
        <n-button type="primary" ghost round @click="showModal = true">
          <template #icon>
            <n-icon>
              <AddOutline/>
            </n-icon>
          </template>
          申请友链
        </n-button>
      </div>
      <n-blockquote class="link-intro">
        欢迎在此交换友链，本站信息如下：
        <br/> 站名：{{ siteStore.siteInfo.siteName || '个人博客' }} | 链接：{{ baseUrl }}
      </n-blockquote>
    </n-card>

    <!-- ================= 友链列表无限滚动展示 ================= -->
    <!-- 关键修复：显式设置较高的 z-index，并允许溢出可见 -->
    <n-infinite-scroll :distance="50" @load="handleLoadMore" class="scroll-area">
      <div class="link-grid">
        <transition-group name="list-pop">
          <div
              v-for="link in linkList"
              :key="link.id"
              class="link-item-wrapper"
              @click="openLink(link.address)"
          >
            <n-card class="link-card widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" hoverable>
              <div class="link-body">
                <n-avatar
                    round
                    :size="64"
                    :src="link.logo"
                    fallback-src="https://oss.example.com/assets/sample.jpg"
                    class="link-logo"
                />
                <div class="link-info">
                  <div class="link-name">{{ link.name }}</div>
                  <div class="link-desc" :title="link.description">{{ link.description }}</div>
                </div>
              </div>
            </n-card>
          </div>
        </transition-group>
      </div>

      <div class="bottom-status">
        <n-spin v-if="loading" size="small"/>
        <n-text v-else-if="noMore && linkList.length > 0" depth="3">没有更多友链了~</n-text>
        <n-empty v-if="!loading && linkList.length === 0" description="暂无友链" class="empty-state"/>
      </div>
    </n-infinite-scroll>

    <!-- ================= 申请友链 弹窗 ================= -->
    <n-modal v-model:show="showModal" preset="card" title="申请友链" style="width: 500px;" :bordered="false"
             class="widget-card">
      <n-form ref="formRef" :model="formModel" :rules="rules">
        <n-form-item label="网站名称" path="name">
          <n-input v-model:value="formModel.name" placeholder="请输入网站名称"/>
        </n-form-item>
        <n-form-item label="网站地址" path="address">
          <n-input v-model:value="formModel.address" placeholder="请输入 https:// 开头的地址"/>
        </n-form-item>
        <n-form-item label="网站Logo" path="logo">
          <n-input v-model:value="formModel.logo" placeholder="请输入图片 URL 地址"/>
        </n-form-item>
        <n-form-item label="网站描述" path="description">
          <n-input v-model:value="formModel.description" type="textarea" placeholder="请简短介绍您的网站"/>
        </n-form-item>
      </n-form>
      <template #footer>
        <n-space justify="end">
          <n-button @click="closeModal">取消</n-button>
          <!-- 严格对接后端提交接口 -->
          <n-button type="primary" :loading="submitting" @click="handleSubmit">确认提交</n-button>
        </n-space>
      </template>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import {ref, onMounted, reactive, computed} from 'vue'
import {LinkOutline, AddOutline} from '@vicons/ionicons5'
import {useThemeStore} from '@/stores/modules/theme'
import {useSiteStore} from '@/stores/modules/site'
import {getLinkListApi, submitLinkApi} from '@/api/link'
import type {LinkVo, SubmitLinkDto} from '@/types/entity'
import {useMessage, type FormInst} from 'naive-ui'

const themeStore = useThemeStore()
const siteStore = useSiteStore()
const message = useMessage()
const baseUrl = computed(() => window.location.origin)
const loading = ref(false)
const noMore = ref(false)
const linkList = ref<LinkVo[]>([])
const pageParams = ref({pageNum: 1, pageSize: 12})

// 提交相关
const showModal = ref(false)
const submitting = ref(false)
const formRef = ref<FormInst | null>(null)
const formModel = reactive<SubmitLinkDto>({
  name: '',
  logo: '',
  description: '',
  address: ''
})

const rules = {
  name: {required: true, message: '请输入网站名称', trigger: 'blur'},
  address: {
    required: true,
    validator: (rule: any, value: string) => /^https?:\/\/.+/.test(value),
    message: '请输入正确的网站地址(http/https)',
    trigger: 'blur'
  },
  logo: {required: true, message: '请输入Logo地址', trigger: 'blur'},
  description: {required: true, message: '请输入网站描述', trigger: 'blur'}
}

const fetchLinks = async () => {
  if (loading.value || noMore.value) return
  loading.value = true
  try {
    const res = await getLinkListApi(pageParams.value.pageNum, pageParams.value.pageSize)
    if (res.code === 200) {
      const {rows, total} = res.data
      if (rows && rows.length > 0) {
        linkList.value.push(...rows)
        pageParams.value.pageNum++
      }
      if (linkList.value.length >= total || rows.length === 0) noMore.value = true
    }
  } catch (error) {
    console.error('获取友链失败:', error)
  } finally {
    loading.value = false
  }
}

const closeModal = () => {
  showModal.value = false
  formModel.name = '';
  formModel.logo = '';
  formModel.description = '';
  formModel.address = '';
}

const handleSubmit = () => {
  formRef.value?.validate(async (errors) => {
    if (!errors) {
      submitting.value = true
      try {
        // 严格对齐后端接口
        const res = await submitLinkApi(formModel)
        if (res.code === 200) {
          message.success('申请提交成功，请等待博主审核')
          closeModal()
        }
      } catch (err) {
        console.error('提交失败:', err)
      } finally {
        submitting.value = false
      }
    }
  })
}

const handleLoadMore = () => fetchLinks()
const openLink = (address: string) => address && window.open(address, '_blank')

onMounted(() => fetchLinks())
</script>

<style scoped>
.link-page {
  display: flex;
  flex-direction: column;
  gap: 24px;
  width: 100%;
}

/*
  核心修复：
  1. 给顶部卡片设置相对定位和较低的 z-index
  2. 给滚动区域设置较高的 z-index
*/
.path-card {
  padding: 12px 20px;
  position: relative;
  z-index: 1; /* 基础层级 */
}

.scroll-area {
  -ms-overflow-style: none;
  scrollbar-width: none;
  position: relative;
  z-index: 2; /* 高于 path-card，确保向上位移时不被遮挡 */
}

.scroll-area::-webkit-scrollbar {
  display: none;
}

.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

.widget-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.path-content {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 1.25rem;
  font-weight: bold;
}

.link-intro {
  margin: 0;
  font-size: 14px;
  color: var(--n-text-color-2);
}

.link-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
  padding: 10px 4px 20px; /* 增加顶部内边距，给位移动画留出空间 */
}

.link-item-wrapper {
  cursor: pointer;
  position: relative;
  z-index: 1;
  transition: z-index 0s;
}

.link-item-wrapper:hover {
  z-index: 100; /* 悬浮时置于最顶层 */
}

.link-card {
  height: 100%;
  transition: all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1) !important;
}

.link-item-wrapper:hover .link-card {
  transform: translateY(-10px); /* 稍微加大位移，动感更强 */
  border: 1px solid v-bind('themeStore.primaryColor') !important;
  box-shadow: 0 12px 24px rgba(0, 0, 0, 0.1) !important;
}

.link-body {
  display: flex;
  align-items: center;
  gap: 16px;
}

.link-logo {
  flex-shrink: 0;
  border: 1px solid var(--n-border-color);
  transition: transform 0.5s cubic-bezier(0.4, 0, 0.2, 1);
}

.link-item-wrapper:hover .link-logo {
  transform: rotate(360deg);
}

.link-info {
  flex: 1;
  min-width: 0;
}

.link-name {
  font-size: 1.1rem;
  font-weight: bold;
  color: var(--n-text-color);
  margin-bottom: 4px;
  transition: color 0.3s;
}

.link-item-wrapper:hover .link-name {
  color: v-bind('themeStore.primaryColor');
}

.link-desc {
  font-size: 13px;
  color: var(--n-text-color-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bottom-status {
  text-align: center;
  padding: 30px 0;
}

.list-pop-enter-active {
  animation: popIn 0.6s cubic-bezier(0.34, 1.56, 0.64, 1) both;
}

@keyframes popIn {
  0% {
    opacity: 0;
    transform: scale(0.9) translateY(20px);
  }
  100% {
    opacity: 1;
    transform: scale(1) translateY(0);
  }
}
</style>