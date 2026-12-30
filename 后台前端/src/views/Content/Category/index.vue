<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="分类名称">
              <n-input v-model:value="queryParams.name" placeholder="请输入分类名称" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="状态">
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
          <n-button v-if="can('content:category:add')" type="primary" @click="handleAdd">
            <template #icon><n-icon :component="AddOutline" /></template>新增分类
          </n-button>
          <n-button v-if="can('content:category:remove')" type="error" :disabled="checkedRowKeys.length === 0" @click="handleBatchDelete">
            <template #icon><n-icon :component="TrashOutline" /></template>批量删除
          </n-button>
        </n-space>
      </div>

      <n-data-table
          remote
          :columns="columns"
          :data="categoryList"
          :loading="loading"
          :row-key="(row: Category) => row.id"
          :pagination="pagination"
          @update:checked-row-keys="handleCheck"
          :scroll-x="1000"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="450">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form ref="formRef" :model="formModel" :rules="rules" label-placement="left" label-width="80px">
          <n-form-item label="分类名称" path="name">
            <n-input v-model:value="formModel.name" placeholder="请输入分类名称" />
          </n-form-item>
          <n-form-item label="描述" path="description">
            <n-input v-model:value="formModel.description" type="textarea" placeholder="请输入分类描述" />
          </n-form-item>
          <n-form-item label="状态" path="status">
            <n-radio-group v-model:value="formModel.status">
              <n-radio value="0">正常</n-radio>
              <n-radio value="1">禁用</n-radio>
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
  useMessage, useDialog, NButton, NSpace, NIcon, NSwitch,
  type DataTableColumns, type FormInst, type FormRules, type DataTableRowKey
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, TrashOutline } from '@vicons/ionicons5'
import { listCategoryApi, getCategoryApi, addCategoryApi, updateCategoryApi, deleteCategoryApi, type Category, type CategoryForm } from '@/api/content/category'

const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()

// ================= 状态声明 =================
const loading = ref(false)
const submitLoading = ref(false)
const showDrawer = ref(false)
const drawerTitle = ref('')
const categoryList = ref<Category[]>([])
const checkedRowKeys = ref<DataTableRowKey[]>([])
const formRef = ref<FormInst | null>(null)

const queryParams = reactive({ pageNum: 1, pageSize: 10, name: undefined, status: undefined })
const statusOptions = [{ label: '正常', value: '0' }, { label: '禁用', value: '1' }]

const initForm = (): CategoryForm => ({ name: '', description: '', status: '0' })
const formModel = ref<CategoryForm>(initForm())

const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.pageNum = 1; queryParams.pageSize = size; getList() }
})

// ================= 核心逻辑 =================
const getList = async () => {
  loading.value = true
  try {
    const res = await listCategoryApi(queryParams)
    if (res.code === 200) {
      categoryList.value = res.data.rows
      pagination.itemCount = Number(res.data.total)
    }
  } finally { loading.value = false }
}

const handleStatusChange = async (row: Category, val: boolean) => {
  const status = val ? '0' : '1'
  dialog.warning({
    title: '提示', content: `确定${val ? '正常' : '禁用'}分类 ${row.name}？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      try {
        const res = await updateCategoryApi({ ...row, status })
        if (res.code === 200) {
          message.success('状态更新成功')
          row.status = status
        }
      } catch { /* 拦截器已处理 */ }
    }
  })
}

const columns: DataTableColumns<Category> = [
  { type: 'selection' },
  { title: '编号', key: 'id', width: 80, align: 'center' },
  { title: '分类名称', key: 'name', width: 150 },
  { title: '描述', key: 'description', ellipsis: true },
  { title: '文章数', key: 'articleCount', width: 100, align: 'center' },
  {
    title: '状态', key: 'status', width: 100, align: 'center',
    render: (row) => h(NSwitch, { disabled: !can('content:category:add'),
      value: row.status === '0',
      onUpdateValue: (val: boolean) => handleStatusChange(row, val)
    })
  },
  {
    title: '操作', key: 'actions', width: 160, align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('content:category:add') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('content:category:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])
  }
]

// ================= 操作函数 =================
const handleQuery = () => { pagination.page = 1; queryParams.pageNum = 1; getList() }
const resetQuery = () => { Object.assign(queryParams, { pageNum: 1, name: undefined, status: undefined }); handleQuery() }
const handleCheck = (keys: DataTableRowKey[]) => { checkedRowKeys.value = keys }

const handleAdd = () => {
  formModel.value = initForm()
  drawerTitle.value = '新增分类'
  showDrawer.value = true
}

const handleEdit = async (row: Category) => {
  const res = await getCategoryApi(row.id)
  if (res.code === 200) {
    formModel.value = res.data
    drawerTitle.value = '修改分类'
    showDrawer.value = true
  }
}

const submitForm = () => {
  formRef.value?.validate(async (errors) => {
    if (errors) return
    submitLoading.value = true
    try {
      const api = formModel.value.id ? updateCategoryApi : addCategoryApi
      const res = await api(formModel.value)
      if (res.code === 200) {
        message.success('保存成功')
        showDrawer.value = false
        getList()
      }
    } finally { submitLoading.value = false }
  })
}

const handleDelete = (row: Category) => {
  dialog.error({
    title: '确认删除',
    content: `确定删除分类 "${row.name}" 吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteCategoryApi(row.id.toString())
      if (res.code === 200) { message.success('删除成功'); getList() }
    }
  })
}

const handleBatchDelete = () => {
  dialog.error({
    title: '批量删除',
    content: `确定删除选中的 ${checkedRowKeys.value.length} 个分类吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteCategoryApi(checkedRowKeys.value.join(','))
      if (res.code === 200) { message.success('批量删除成功'); checkedRowKeys.value = []; getList() }
    }
  })
}

onMounted(getList)

const rules: FormRules = {
  name: { required: true, message: '请输入分类名称', trigger: 'blur' }
}
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
</style>