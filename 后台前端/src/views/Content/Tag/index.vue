<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="标签名称">
              <n-input v-model:value="queryParams.name" placeholder="请输入标签名称" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="备注">
              <n-input v-model:value="queryParams.remark" placeholder="请输入备注" clearable @keyup.enter="handleQuery" />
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
          <n-button v-if="can('content:tag:add')" type="primary" @click="handleAdd">
            <template #icon><n-icon :component="AddOutline" /></template>新增标签
          </n-button>
          <n-button v-if="can('content:tag:remove')" type="error" :disabled="checkedRowKeys.length === 0" @click="handleBatchDelete">
            <template #icon><n-icon :component="TrashOutline" /></template>批量删除
          </n-button>
        </n-space>
      </div>

      <n-data-table
          remote
          :columns="columns"
          :data="tagList"
          :loading="loading"
          :row-key="(row: Tag) => row.id"
          :pagination="pagination"
          @update:checked-row-keys="handleCheck"
          :scroll-x="800"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="450">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form ref="formRef" :model="formModel" :rules="rules" label-placement="left" label-width="80px">
          <n-form-item label="标签名称" path="name">
            <n-input v-model:value="formModel.name" placeholder="请输入标签名称" />
          </n-form-item>
          <n-form-item label="备注" path="remark">
            <n-input v-model:value="formModel.remark" type="textarea" placeholder="请输入备注信息" />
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
  useMessage, useDialog, NButton, NSpace, NIcon,
  type DataTableColumns, type FormInst, type FormRules, type DataTableRowKey
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, TrashOutline } from '@vicons/ionicons5'
import { listTagApi, getTagApi, addTagApi, updateTagApi, deleteTagApi, type Tag, type TagForm } from '@/api/content/tag'

const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()

// ================= 状态声明 =================
const loading = ref(false)
const submitLoading = ref(false)
const showDrawer = ref(false)
const drawerTitle = ref('')
const tagList = ref<Tag[]>([])
const checkedRowKeys = ref<DataTableRowKey[]>([])
const formRef = ref<FormInst | null>(null)

const queryParams = reactive({ pageNum: 1, pageSize: 10, name: undefined, remark: undefined })

const initForm = (): TagForm => ({ name: '', remark: '' })
const formModel = ref<TagForm>(initForm())

const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.pageNum = 1; queryParams.pageSize = size; getList() }
})

// ================= 核心逻辑 =================
const getList = async () => {
  loading.value = true
  try {
    const res = await listTagApi(queryParams)
    if (res.code === 200) {
      tagList.value = res.data.rows
      pagination.itemCount = Number(res.data.total)
    }
  } finally { loading.value = false }
}

const columns: DataTableColumns<Tag> = [
  { type: 'selection' },
  { title: '编号', key: 'id', width: 80, align: 'center' },
  { title: '标签名称', key: 'name', width: 150 },
  { title: '备注', key: 'remark', ellipsis: true },
  {
    title: '操作', key: 'actions', width: 160, align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('content:tag:add') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('content:tag:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])
  }
]

// ================= 操作函数 =================
const handleQuery = () => { pagination.page = 1; queryParams.pageNum = 1; getList() }
const resetQuery = () => { Object.assign(queryParams, { pageNum: 1, name: undefined, remark: undefined }); handleQuery() }
const handleCheck = (keys: DataTableRowKey[]) => { checkedRowKeys.value = keys }

const handleAdd = () => {
  formModel.value = initForm()
  drawerTitle.value = '新增标签'
  showDrawer.value = true
}

const handleEdit = async (row: Tag) => {
  const res = await getTagApi(row.id)
  if (res.code === 200) {
    formModel.value = res.data
    drawerTitle.value = '修改标签'
    showDrawer.value = true
  }
}

const submitForm = () => {
  formRef.value?.validate(async (errors) => {
    if (errors) return
    submitLoading.value = true
    try {
      const api = formModel.value.id ? updateTagApi : addTagApi
      const res = await api(formModel.value)
      if (res.code === 200) {
        message.success('保存成功')
        showDrawer.value = false
        getList()
      }
    } finally { submitLoading.value = false }
  })
}

const handleDelete = (row: Tag) => {
  dialog.error({
    title: '确认删除',
    content: `确定删除标签 "${row.name}" 吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteTagApi(row.id.toString())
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
    content: `确定删除选中的 ${checkedRowKeys.value.length} 个标签吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteTagApi(checkedRowKeys.value.join(','))
      if (res.code === 200) {
        message.success('批量删除成功')
        checkedRowKeys.value = []
        getList()
      }
    }
  })
}

onMounted(getList)

const rules: FormRules = {
  name: { required: true, message: '请输入标签名称', trigger: 'blur' }
}
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
</style>