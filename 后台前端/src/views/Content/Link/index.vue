<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="网站名称">
              <n-input v-model:value="queryParams.name" placeholder="请输入网站名称" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="审核状态">
              <n-select v-model:value="queryParams.status" :options="statusOptions" placeholder="请选择状态" clearable @update:value="handleQuery" />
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
          <n-button v-if="can('content:link:add')" type="primary" @click="handleAdd">
            <template #icon><n-icon :component="AddOutline" /></template>新增友链
          </n-button>
          <n-button v-if="can('content:link:remove')" type="error" :disabled="checkedRowKeys.length === 0" @click="handleBatchDelete">
            <template #icon><n-icon :component="TrashOutline" /></template>批量删除
          </n-button>
        </n-space>
      </div>

      <n-data-table
          remote
          :columns="columns"
          :data="linkList"
          :loading="loading"
          :row-key="(row: Link) => row.id"
          :pagination="pagination"
          @update:checked-row-keys="handleCheck"
          :scroll-x="1000"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="500">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form
            ref="formRef"
            :model="formModel"
            :rules="rules"
            label-placement="left"
            label-width="90px"
            require-mark-placement="right-hanging"
        >
          <n-form-item label="网站名称" path="name">
            <n-input v-model:value="formModel.name" placeholder="请输入网站名称" clearable />
          </n-form-item>
          <n-form-item label="网站Logo" path="logo">
            <n-input v-model:value="formModel.logo" placeholder="请输入Logo图片URL (http/https)" clearable />
          </n-form-item>
          <n-form-item label="网站地址" path="address">
            <n-input v-model:value="formModel.address" placeholder="请输入网站URL (http/https)" clearable />
          </n-form-item>
          <n-form-item label="描述" path="description">
            <n-input v-model:value="formModel.description" type="textarea" placeholder="请输入友链描述" clearable />
          </n-form-item>
          <n-form-item label="审核状态" path="status">
            <n-radio-group v-model:value="formModel.status">
              <n-radio value="0">通过</n-radio>
              <n-radio value="1">拒绝</n-radio>
              <n-radio value="2">待审核</n-radio>
            </n-radio-group>
          </n-form-item>
        </n-form>
        <template #footer>
          <n-space justify="end">
            <n-button @click="showDrawer = false">取消</n-button>
            <n-button type="primary" :loading="submitLoading" @click="submitForm">确定</n-button>
          </n-space>
        </template>
      </n-drawer-content>
    </n-drawer>
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/modules/user'
import { ref, reactive, onMounted, h } from 'vue'
import {
  useMessage, useDialog, NButton, NSpace, NIcon, NAvatar, NTag,
  type DataTableColumns, type FormInst, type FormRules, type DataTableRowKey
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, TrashOutline } from '@vicons/ionicons5'
import {
  listLinkApi, getLinkApi, addLinkApi, updateLinkApi, deleteLinkApi, changeLinkStatusApi,
  type Link, type LinkForm
} from '@/api/content/link'

const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()

// ================= 状态声明 =================
const loading = ref(false)
const submitLoading = ref(false)
const showDrawer = ref(false)
const drawerTitle = ref('')
const linkList = ref<Link[]>([])
const checkedRowKeys = ref<DataTableRowKey[]>([])
const formRef = ref<FormInst | null>(null)

const queryParams = reactive({ pageNum: 1, pageSize: 10, name: undefined, status: undefined })
const statusOptions = [
  { label: '通过', value: '0' },
  { label: '未通过', value: '1' },
  { label: '待审核', value: '2' }
]

const initForm = (): LinkForm => ({ name: '', logo: '', description: '', address: '', status: '0' })
const formModel = ref<LinkForm>(initForm())

const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.pageNum = 1; queryParams.pageSize = size; getList() }
})

// ================= 核心逻辑 =================
const getList = async () => {
  loading.value = true
  try {
    const res = await listLinkApi(queryParams)
    if (res.code === 200) {
      linkList.value = res.data.rows
      pagination.itemCount = Number(res.data.total)
    }
  } finally { loading.value = false }
}

const columns: DataTableColumns<Link> = [
  { type: 'selection' },
  { title: '编号', key: 'id', width: 60, align: 'center' },
  {
    title: 'Logo', key: 'logo', width: 80, align: 'center',
    render: (row) => h(NAvatar, { round: true, size: 'small', src: row.logo, fallbackSrc: 'https://07akioni.oss-cn-beijing.aliyuncs.com/07akioni.jpeg' })
  },
  { title: '网站名称', key: 'name', width: 150, ellipsis: true },
  {
    title: '网站地址', key: 'address', width: 200, ellipsis: true,
    render: (row) => h('a', { href: row.address, target: '_blank', style: 'color: var(--n-primary-color); text-decoration: none;' }, row.address)
  },
  {
    title: '状态', key: 'status', width: 100, align: 'center',
    render: (row) => {
      const statusMap: Record<string, { type: any, label: string }> = {
        '0': { type: 'success', label: '通过' },
        '1': { type: 'error', label: '拒绝' },
        '2': { type: 'warning', label: '待审核' }
      }
      const config = statusMap[row.status] || { type: 'default', label: '未知' }
      return h(NTag, { type: config.type, size: 'small', round: true }, { default: () => config.label })
    }
  },
  {
    title: '操作', key: 'actions', width: 160, align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('content:link:add') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('content:link:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])
  }
]

// ================= 操作函数 =================
const handleQuery = () => { pagination.page = 1; queryParams.pageNum = 1; getList() }
const resetQuery = () => { Object.assign(queryParams, { pageNum: 1, name: undefined, status: undefined }); handleQuery() }
const handleCheck = (keys: DataTableRowKey[]) => { checkedRowKeys.value = keys }

const handleAdd = () => {
  formModel.value = initForm()
  drawerTitle.value = '新增友链'
  showDrawer.value = true
}

const handleEdit = async (row: Link) => {
  const res = await getLinkApi(row.id)
  if (res.code === 200) {
    formModel.value = res.data
    drawerTitle.value = '修改友链'
    showDrawer.value = true
  }
}

const submitForm = () => {
  formRef.value?.validate(async (errors) => {
    if (errors) return
    submitLoading.value = true
    try {
      const api = formModel.value.id ? updateLinkApi : addLinkApi
      const res = await api(formModel.value)
      if (res.code === 200) {
        message.success('保存成功')
        showDrawer.value = false
        getList()
      }
    } finally { submitLoading.value = false }
  })
}

const handleDelete = (row: Link) => {
  dialog.error({
    title: '确认删除',
    content: `确定删除友链 "${row.name}" 吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteLinkApi(row.id.toString())
      if (res.code === 200) {
        message.success('删除成功')
        getList()
      }
    }
  })
}

const handleBatchDelete = () => {
  dialog.error({
    title: '批量删除',
    content: `确定删除选中的 ${checkedRowKeys.value.length} 个友链吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteLinkApi(checkedRowKeys.value.join(','))
      if (res.code === 200) {
        message.success('批量删除成功')
        checkedRowKeys.value = []
        getList()
      }
    }
  })
}

onMounted(getList)

const urlPattern = /^https?:\/\/.+/
const rules: FormRules = {
  name: [
    { required: true, message: '请输入网站名称', trigger: 'blur' },
    { max: 50, message: '网站名称最多 50 个字符', trigger: ['blur', 'input'] }
  ],
  address: [
    { required: true, message: '请输入网站地址', trigger: 'blur' },
    { pattern: urlPattern, message: '请输入合法的完整URL (以 http:// 或 https:// 开头)', trigger: ['blur', 'input'] }
  ],
  logo: [
    { required: true, message: '请输入Logo图片地址', trigger: 'blur' },
    { pattern: urlPattern, message: '请输入合法的完整URL (以 http:// 或 https:// 开头)', trigger: ['blur', 'input'] }
  ],
  description: [
    { required: true, message: '请输入友链描述', trigger: 'blur' },
    { max: 200, message: '描述最多 200 个字符', trigger: ['blur', 'input'] }
  ]
}
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
</style>