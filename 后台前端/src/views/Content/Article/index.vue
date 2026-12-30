<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form ref="queryRef" :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="文章标题" path="title">
              <n-input v-model:value="queryParams.title" placeholder="请输入标题关键字" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="文章摘要" path="summary">
              <n-input v-model:value="queryParams.summary" placeholder="请输入摘要关键字" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item>
              <n-space>
                <n-button type="primary" @click="handleQuery">
                  <template #icon><n-icon :component="SearchOutline" /></template>搜索
                </n-button>
                <n-button @click="resetQuery">
                  <template #icon><n-icon :component="RefreshOutline" /></template>重置
                </n-button>
              </n-space>
            </n-form-item>
          </n-grid-item>
        </n-grid>
      </n-form>
    </n-card>

    <n-card :bordered="false" class="table-card">
      <div class="table-toolbar">
        <n-space>
          <n-button v-if="can('content:article:writer') && can('content:article:add')" type="primary" @click="handleAdd">
            <template #icon><n-icon :component="AddOutline" /></template>发布文章
          </n-button>
          <n-button v-if="can('content:article:remove')" type="error" :disabled="checkedRowKeys.length === 0" @click="handleBatchDelete">
            <template #icon><n-icon :component="TrashOutline" /></template>批量删除
          </n-button>
          <n-button v-if="can('content:article:edit')" type="warning" @click="handleSyncEs">
            <template #icon><n-icon :component="SyncOutline" /></template>同步到 ES
          </n-button>
        </n-space>
      </div>

      <n-data-table
          remote
          :columns="columns"
          :data="articleList"
          :loading="loading"
          :row-key="(row: Article) => row.id"
          :pagination="pagination"
          @update:checked-row-keys="handleCheck"
          :scroll-x="1300"
      />
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/modules/user'
import { ref, reactive, onMounted, h } from 'vue'
import { useRouter } from 'vue-router'
import { useMessage, useDialog, NButton, NSpace, NIcon, NTag, NImage, type DataTableColumns, type DataTableRowKey } from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, TrashOutline, SyncOutline } from '@vicons/ionicons5'

// 只引入列表和操作需要的 API
import { listArticleApi, deleteArticleApi, syncArticleToEsApi, type Article } from '@/api/content/article'

const { can } = useUserStore()
const message = useMessage()
const router = useRouter()
const dialog = useDialog()

// ================= 状态声明 =================
const loading = ref(false)
const articleList = ref<Article[]>([])
const checkedRowKeys = ref<DataTableRowKey[]>([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, title: undefined, summary: undefined })

// ================= 交互与列表加载 =================
const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 30, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.pageNum = 1; queryParams.pageSize = size; getList() }
})

const getList = async () => {
  loading.value = true
  try {
    const res = await listArticleApi(queryParams)
    if (res.code === 200) { articleList.value = res.data.rows; pagination.itemCount = Number(res.data.total) }
  } finally { loading.value = false }
}

const handleQuery = () => { pagination.page = 1; queryParams.pageNum = 1; getList() }
const resetQuery = () => { Object.assign(queryParams, { pageNum: 1, title: undefined, summary: undefined }); handleQuery() }
const handleCheck = (keys: DataTableRowKey[]) => { checkedRowKeys.value = keys }

// ================= 核心跳转逻辑 =================
const handleAdd = () => {
  router.push({ name: 'write' })
}

const handleEdit = (row: Article) => {
  router.push({ name: 'write', query: { id: row.id } })
}

// ================= 业务操作逻辑 =================
const handleDelete = (row: Article) => {
  dialog.error({
    title: '确认删除', content: `确定删除文章 "${row.title}" 吗？此操作无法撤销。`,
    positiveText: '确定删除', negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteArticleApi(row.id.toString())
      if (res.code === 200) { message.success('删除成功'); getList() }
    }
  })
}

const handleBatchDelete = () => {
  dialog.error({
    title: '批量删除', content: `确定删除选中的 ${checkedRowKeys.value.length} 篇文章吗？此操作无法撤销。`,
    positiveText: '确定删除', negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteArticleApi(checkedRowKeys.value.join(','))
      if (res.code === 200) { message.success('批量删除成功'); checkedRowKeys.value = []; getList() }
    }
  })
}

const handleSyncEs = () => {
  dialog.info({
    title: 'ES 同步确认', content: '确定要将所有正常状态的文章同步到 Elasticsearch 吗？这可能需要一些时间。',
    positiveText: '开始同步', negativeText: '取消',
    onPositiveClick: async () => {
      const res = await syncArticleToEsApi()
      if (res.code === 200) message.success(res.msg || '同步任务已提交后台执行')
    }
  })
}

// ================= 表格配置 =================
const columns: DataTableColumns<Article> = [
  { type: 'selection' },
  { title: '封面', key: 'thumbnail', width: 100, align: 'center', render: (row) => h(NImage, { width: 60, height: 40, src: row.thumbnail, objectFit: 'cover', style: 'border-radius: 4px;' }) },
  { title: '标题', key: 'title', ellipsis: true },
  { title: '分类', key: 'categoryName', width: 120, render: (row) => h(NTag, { type: 'primary', bordered: false }, { default: () => row.categoryName || '未分类' }) },
  { title: '状态', key: 'status', width: 90, align: 'center', render: (row) => h(NTag, { type: row.status === '0' ? 'success' : 'warning', bordered: false }, { default: () => row.status === '0' ? '已发布' : '草稿' }) },
  { title: '置顶', key: 'isTop', width: 80, align: 'center', render: (row) => h(NTag, { type: row.isTop === '1' ? 'error' : 'default', bordered: false }, { default: () => row.isTop === '1' ? '置顶' : '否' }) },
  { title: '浏览量', key: 'viewCount', width: 90, align: 'center' },
  { title: '发布时间', key: 'createTime', width: 170 },
  { title: '操作', key: 'actions', width: 160, align: 'center', render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('content:article:writer') && can('content:article:edit') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('content:article:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])}
]
onMounted(getList)
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
</style>