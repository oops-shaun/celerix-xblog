<template>
  <div class="write-container">
    <div class="write-header">
      <div class="header-left">
        <n-button quaternary @click="router.back()">
          <template #icon><n-icon :component="ArrowBackOutline" /></template>
          <span class="hidden-xs">返回</span>
        </n-button>
      </div>

      <div class="header-center">
        <n-input
            v-model:value="formModel.title"
            placeholder="请输入文章标题..."
            class="title-input"
            :bordered="false"
        />
      </div>

      <div class="header-right">
        <n-space>
          <n-button secondary @click="handleSave(true)" :loading="submitLoading">
            <template #icon><n-icon :component="SaveOutline" /></template>
            <span class="hidden-xs">保存草稿</span>
          </n-button>

          <n-button type="primary" @click="showPublishDrawer = true">
            <template #icon><n-icon :component="PaperPlaneOutline" /></template>
            <span class="hidden-xs">发布配置</span>
          </n-button>
        </n-space>
      </div>
    </div>

    <div class="editor-wrapper">
      <MdEditor
          ref="editorRef"
          v-model="articleContent"
          :theme="themeStore.isDark ? 'dark' : 'light'"
          :toolbars="toolbars"
          :no-prettier="true"
          @onUploadImg="handleEditorImageSelect"
          placeholder="开始你的创作... 支持图片拖拽和粘贴"
      >
        <template #defToolbars>
          <DropdownToolbar
              title="丰富表情包"
              :visible="emojiVisible"
              @onChange="emojiVisible = $event"
          >
            <template #trigger>
              <n-icon
                  size="18"
                  :component="HappyOutline"
                  style="transform: translateY(2px);"
              />
            </template>

            <template #overlay>
              <div class="custom-emoji-picker">
                <EmojiPicker
                    :native="true"
                    :theme="themeStore.isDark ? 'dark' : 'light'"
                    @select="onSelectEmoji"
                />
              </div>
            </template>
          </DropdownToolbar>
        </template>
      </MdEditor>
    </div>

    <n-drawer
        v-model:show="showPublishDrawer"
        :width="isMobile ? '100%' : 450"
        placement="right"
        :z-index="99999"
    >
      <n-drawer-content title="文章发布设置" closable>
        <n-form
            ref="formRef"
            :model="formModel"
            :rules="rules"
            label-placement="top"
            require-mark-placement="right-hanging"
        >

          <n-form-item label="文章封面" path="thumbnail">
            <n-upload
                action="#"
                :custom-request="handleCoverSelect"
                :show-file-list="false"
                accept="image/png, image/jpeg"
            >
              <div class="cover-upload-box">
                <img
                    v-if="localCoverPreview || formModel.thumbnail"
                    :src="localCoverPreview || formModel.thumbnail"
                    class="preview-img"
                />

                <div v-else class="upload-placeholder">
                  <n-icon :component="ImageOutline" size="40" />
                  <span>选择封面图</span>
                </div>
              </div>
            </n-upload>
          </n-form-item>

          <n-form-item label="所属分类" path="categoryId">
            <n-select
                v-model:value="formModel.categoryId"
                :options="categoryOptionsWithAction"
                label-field="name"
                value-field="id"
                placeholder="请选择分类"
                clearable
                @update:value="handleCategorySelect"
            />
          </n-form-item>

          <n-form-item label="文章标签" path="tags">
            <n-select
                v-model:value="formModel.tags"
                multiple
                :options="tagOptions"
                label-field="name"
                value-field="id"
                placeholder="请选择标签"
                clearable
            />
          </n-form-item>

          <n-form-item label="文章摘要" path="summary">
            <n-input
                v-model:value="formModel.summary"
                type="textarea"
                placeholder="好的摘要能吸引更多读者..."
                :autosize="{ minRows: 3, maxRows: 5 }"
            />
          </n-form-item>

          <n-form-item label="高级选项">
            <n-space size="large">
              <n-checkbox v-model:checked="isTopBool">
                置顶
              </n-checkbox>

              <n-checkbox v-model:checked="isCommentBool">
                允许评论
              </n-checkbox>
            </n-space>
          </n-form-item>
        </n-form>

        <template #footer>
          <n-space justify="end">
            <n-button @click="showPublishDrawer = false">
              取消
            </n-button>

            <n-button
                type="primary"
                :loading="submitLoading"
                @click="handleSave(false)"
            >
              确认并发布
            </n-button>
          </n-space>
        </template>
      </n-drawer-content>
    </n-drawer>

    <n-modal v-model:show="showCategoryModal" :mask-closable="false" :z-index="100000">
      <n-card
          style="width: 380px"
          title="新增分类"
          :bordered="false"
          size="small"
          closable
          @close="showCategoryModal = false"
      >
        <n-form
            ref="categoryFormRef"
            :model="categoryForm"
            :rules="categoryRules"
            label-placement="top"
        >
          <n-form-item label="分类名称" path="name">
            <n-input
                v-model:value="categoryForm.name"
                placeholder="请输入分类名称"
                clearable
            />
          </n-form-item>
          <n-form-item label="描述">
            <n-input
                v-model:value="categoryForm.description"
                placeholder="可选描述"
            />
          </n-form-item>
        </n-form>
        <template #footer>
          <n-space justify="end">
            <n-button @click="showCategoryModal = false">取消</n-button>
            <n-button type="primary" :loading="categoryAdding" @click="handleAddCategory">
              确认
            </n-button>
          </n-space>
        </template>
      </n-card>
    </n-modal>
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/modules/user'
import { ref, onMounted, computed, reactive, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import {
  useMessage,
  useDialog,
  type FormInst,
  type FormRules
} from 'naive-ui'

import {
  ArrowBackOutline,
  ImageOutline,
  HappyOutline,
  SaveOutline,
  PaperPlaneOutline,
  AddOutline
} from '@vicons/ionicons5'

import {
  MdEditor,
  DropdownToolbar,
  type ExposeParam
} from 'md-editor-v3'

import 'md-editor-v3/lib/style.css'

import EmojiPicker from 'vue3-emoji-picker'
// @ts-ignore
import 'vue3-emoji-picker/css'

import { useThemeStore } from '@/stores/modules/theme'
import {
  type Category,
  listAllCategoryApi,
  addCategoryApi
} from '@/api/content/category'

import {
  listAllTagApi,
  type Tag
} from '@/api/content/tag'

import {
  getArticleApi,
  addArticleApi,
  updateArticleApi,
  uploadArticleImageApi
} from '@/api/content/article'

import { useWindowSize } from '@vueuse/core'

const router = useRouter()
const route = useRoute()
const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()
const themeStore = useThemeStore()

const { width } = useWindowSize()
const isMobile = computed(() => width.value < 600)

const toolbars = [
  'bold',
  'underline',
  'italic',
  '-',
  'title',
  'strikeThrough',
  'sub',
  'sup',
  'quote',
  'unorderedList',
  'orderedList',
  'task',
  '-',
  'codeRow',
  'code',
  'link',
  'image',
  'table',
  'mermaid',
  'katex',
  '-',
  'revoke',
  'next',
  'save',
  0,
  '=',
  'pageFullscreen',
  'fullscreen',
  'preview',
  'htmlPreview',
  'catalog',
  'github'
] as any[]

const showPublishDrawer = ref(false)
const submitLoading = ref(false)
const formRef = ref<FormInst | null>(null)

const pendingCoverFile = ref<File | null>(null)
const localCoverPreview = ref('')

const editorImagesMap = reactive(new Map<string, File>())

const DRAFT_CACHE_KEY = 'article_full_form_draft'

const draftCacheKey = computed(() => {
  return formModel.value.id
    ? `${DRAFT_CACHE_KEY}_${formModel.value.id}`
    : DRAFT_CACHE_KEY
})

const formModel = ref({
  id: undefined as number | undefined,
  title: '',
  content: '',
  summary: '',
  categoryId: null as number | null,
  tags: [] as number[],
  thumbnail: '',
  isTop: '0',
  isComment: '1',
  status: '0'
})

/**
 * 核心修复：
 * 编辑器内容独立维护
 */
const articleContent = ref('')

const categoryOptions = ref<Category[]>([])
const tagOptions = ref<Tag[]>([])

const isTopBool = computed({
  get: () => formModel.value.isTop === '1',
  set: (v) => formModel.value.isTop = v ? '1' : '0'
})

const isCommentBool = computed({
  get: () => formModel.value.isComment === '1',
  set: (v) => formModel.value.isComment = v ? '1' : '0'
})

const editorRef = ref<ExposeParam>()
const emojiVisible = ref(false)

const showCategoryModal = ref(false)
const previousCategoryId = ref<number | null>(null)

const categoryOptionsWithAction = computed(() => {
  const options = [...categoryOptions.value]
  if (!can('content:category:add')) return options
  options.push({
    id: -1,
    name: '+ 新增分类',
    description: '',
    status: '0'
  } as Category)
  return options
})

const handleCategorySelect = (value: number | null) => {
  if (value === -1) {
    formModel.value.categoryId = previousCategoryId.value
    showCategoryModal.value = true
  } else {
    previousCategoryId.value = value
  }
}

const categoryAdding = ref(false)
const categoryFormRef = ref<FormInst | null>(null)
const categoryForm = reactive({ name: '', description: '' })
const categoryRules: FormRules = {
  name: { required: true, message: '分类名称不能为空', trigger: 'blur' }
}

const handleAddCategory = async () => {
  categoryFormRef.value?.validate(async (errors) => {
    if (errors) return
    categoryAdding.value = true
    try {
      const res = await addCategoryApi({ name: categoryForm.name, description: categoryForm.description, status: '0' })
      if (res.code === 200) {
        message.success('分类添加成功')
        const newName = categoryForm.name
        categoryForm.name = ''
        categoryForm.description = ''
        const cRes = await listAllCategoryApi()
        if (cRes.code === 200) {
          categoryOptions.value = cRes.data
          const newCat = cRes.data.find((c: Category) => c.name === newName)
          if (newCat) {
            formModel.value.categoryId = newCat.id
            previousCategoryId.value = newCat.id
          }
        }
        showCategoryModal.value = false
      }
    } catch (e) {
      console.error('新增分类失败:', e)
    } finally {
      categoryAdding.value = false
    }
  })
}

const onSelectEmoji = (emoji: any) => {
  editorRef.value?.insert(() => {
    return {
      targetValue: emoji.i,
      select: false,
      deviationStart: 0,
      deviationEnd: 0
    }
  })

  emojiVisible.value = false
}

let saveTimer: any = null

/**
 * 核心修复：
 * 不再 deep watch 整个 formModel
 */
watch(articleContent, (newContent) => {
  if (saveTimer) clearTimeout(saveTimer)

  saveTimer = setTimeout(() => {
    if (newContent && newContent.trim().length > 5) {
      formModel.value.content = newContent

      localStorage.setItem(
          draftCacheKey.value,
          JSON.stringify(formModel.value)
      )
    }
  }, 2000)
})

const handleCoverSelect = ({ file }: any) => {
  pendingCoverFile.value = file.file
  localCoverPreview.value = URL.createObjectURL(file.file)
}

const handleEditorImageSelect = (
    files: File[],
    callback: (urls: string[]) => void
) => {
  const blobUrls = files.map(file => {
    const url = URL.createObjectURL(file)

    editorImagesMap.set(url, file)

    return url
  })

  callback(blobUrls)
}

const uploadAllImages = async () => {
  const safeTitle = formModel.value.title || '未命名草稿'

  if (pendingCoverFile.value) {
    const fd = new FormData()

    fd.append('image', pendingCoverFile.value)
    fd.append('title', safeTitle)

    const res = await uploadArticleImageApi(fd)

    if (res.code === 200) {
      formModel.value.thumbnail = res.data
    }
  }

  let finalContent = articleContent.value

  const uploadTasks = Array.from(editorImagesMap.entries()).map(
      async ([blobUrl, file]) => {
        if (finalContent.includes(blobUrl)) {
          const fd = new FormData()

          fd.append('image', file)
          fd.append('title', safeTitle)

          const res = await uploadArticleImageApi(fd)

          if (res.code === 200) {
            const markdownSafeUrl = `<${res.data}>`

            finalContent = finalContent
                .split(blobUrl)
                .join(markdownSafeUrl)
          }
        }
      }
  )

  await Promise.all(uploadTasks)

  return finalContent
}

const executeSave = async (isDraft: boolean) => {
  if (!can(formModel.value.id ? 'content:article:edit' : 'content:article:add')) {
    return message.error('没有保存该文章的权限')
  }
  if (!formModel.value.title) {
    return message.warning('请输入标题')
  }

  submitLoading.value = true

  try {
    const processedContent = await uploadAllImages()

    articleContent.value = processedContent
    formModel.value.content = processedContent

    formModel.value.status = isDraft ? '1' : '0'

    const api = formModel.value.id
        ? updateArticleApi
        : addArticleApi

    const res = await api(formModel.value)

    if (res.code === 200) {
      localStorage.removeItem(draftCacheKey.value)

      message.success(
          isDraft ? '草稿已保存' : '文章发布成功'
      )

      if (isDraft) {
        formModel.value = {
          id: undefined,
          title: '',
          content: '',
          summary: '',
          categoryId: null,
          tags: [],
          thumbnail: '',
          isTop: '0',
          isComment: '1',
          status: '0'
        }
        articleContent.value = ''
        if (localCoverPreview.value) URL.revokeObjectURL(localCoverPreview.value)
        localCoverPreview.value = ''
        pendingCoverFile.value = null
        editorImagesMap.clear()
      } else {
        router.back()
      }
    }
  } finally {
    submitLoading.value = false
  }
}

const handleSave = (isDraft: boolean) => {
  if (isDraft) {
    executeSave(true)
  } else {
    formRef.value?.validate((errors) => {
      if (!errors) {
        executeSave(false)
      }
    })
  }
}

onMounted(async () => {
  const [cRes, tRes] = await Promise.all([
    listAllCategoryApi(),
    listAllTagApi()
  ])

  if (cRes.code === 200) {
    categoryOptions.value = cRes.data
  }

  if (tRes.code === 200) {
    tagOptions.value = tRes.data
  }

  const id = route.query.id

  if (id) {
    const res = await getArticleApi(Number(id))

    if (res.code === 200) {
      const data = res.data

      formModel.value = {
        id: data.id,
        title: data.title || '',
        content: data.content || '',
        summary: data.summary || '',
        categoryId: data.categoryId || null,
        tags: data.tags
            ? data.tags.map((t: any) => t.id)
            : [],
        thumbnail: data.thumbnail || '',
        isTop: String(data.isTop ?? '0'),
        isComment: String(data.isComment ?? '1'),
        status: String(data.status ?? '0')
      }

      articleContent.value = data.content || ''
      previousCategoryId.value = data.categoryId || null
    }
  }

  const localDraftRaw = localStorage.getItem(draftCacheKey.value)

  if (localDraftRaw) {
    try {
      const localDraft = JSON.parse(localDraftRaw)

      if (
          localDraft.content !== formModel.value.content &&
          localDraft.content.length > 5
      ) {
        dialog.info({
          title: '恢复未保存的内容',
          content:
              '检测到本地存有比服务器更新的编辑快照（包含标题、分类等所有配置），是否恢复？',
          positiveText: '恢复全部',
          negativeText: '丢弃',

          onPositiveClick: () => {
            formModel.value = { ...localDraft }

            articleContent.value = localDraft.content || ''

            message.success('已恢复本地快照')
          },

          onNegativeClick: () => {
            localStorage.removeItem(draftCacheKey.value)
          }
        })
      }
    } catch (e) {
      console.error('解析本地草稿失败', e)
    }
  }
})

const rules: FormRules = {
  categoryId: {
    type: 'number',
    required: true,
    message: '请选择文章分类',
    trigger: ['blur', 'change']
  }
}
</script>

<style scoped>
.write-container {
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background: var(--n-color);
}

.write-header {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  border-bottom: 1px solid var(--n-border-color);
  gap: 20px;
  flex-shrink: 0;
}

.header-center {
  flex: 1;
  max-width: 800px;
  margin: 0 auto;
}

.title-input :deep(.n-input__input-el),
.title-input :deep(.n-input__placeholder) {
  font-size: 20px;
  font-weight: bold;
  text-align: center;
}

/* 编辑器容器 */
.editor-wrapper {
  flex: 1;
  min-height: 0;
  display: flex;
  isolation: isolate;
  position: relative;
  z-index: 0;

  /* 调整为更合理的安全距离 */
  padding-bottom: 16px;
  box-sizing: border-box;
}

@media (max-width: 600px) {
  .editor-wrapper {
    padding-bottom: 12px;
  }
}

/* 编辑器主体 */
:deep(.md-editor) {
  flex: 1;
  height: 100%;
  min-height: 0;
  border: none;
}

/* 确保编辑器内部元素不遮挡外层抽屉/弹窗 */
:deep(.md-editor .md-editor-dropdown),
:deep(.md-editor .md-editor-toolbar-wrapper),
:deep(.md-editor .md-editor-modal),
:deep(.md-editor .md-editor-overlay) {
  z-index: 1 !important;
}

/* 编辑器内容 */
:deep(.md-editor-content) {
  height: 100%;
  min-height: 0;
}

/* 不再修改 preview 内部高度计算 */
:deep(.md-editor-preview-wrapper) {
  overflow-y: auto !important;
}

.cover-upload-box {
  width: 100%;
  height: 160px;
  border: 2px dashed var(--n-border-color);
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  overflow: hidden;
  background-color: var(--n-action-color);
  transition: border-color 0.3s;
}

.cover-upload-box:hover {
  border-color: var(--n-primary-color);
}

.preview-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.upload-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: var(--n-text-color-3);
  gap: 8px;
  font-size: 13px;
}

.custom-emoji-picker {
  z-index: 9999;
}

@media (max-width: 600px) {
  .hidden-xs {
    display: none !important;
  }

  .write-header {
    padding: 0 10px;
    gap: 8px;
  }

  .title-input :deep(.n-input__input-el),
  .title-input :deep(.n-input__placeholder) {
    font-size: 16px;
  }

  .editor-wrapper {
    padding-bottom: 40px;
  }
}

</style>