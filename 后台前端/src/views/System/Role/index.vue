<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="角色名称">
              <n-input v-model:value="queryParams.roleName" placeholder="请输入角色名称" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="状态">
              <n-select v-model:value="queryParams.status" :options="statusOptions" placeholder="角色状态" clearable @update:value="handleQuery" />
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
        <n-button v-if="can('system:role:add')" type="primary" @click="handleAdd">
          <template #icon><n-icon :component="AddOutline" /></template>新增角色
        </n-button>
      </div>
      <n-data-table
          remote
          :columns="columns"
          :data="roleList"
          :loading="loading"
          :row-key="(row: Role) => row.id"
          :pagination="pagination"
          :scroll-x="1000"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="550">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form ref="formRef" :model="formModel" :rules="rules" label-placement="left" label-width="90px">
          <n-form-item label="角色名称" path="roleName">
            <n-input v-model:value="formModel.roleName" placeholder="请输入角色名称" />
          </n-form-item>
          <n-form-item label="权限字符" path="roleKey">
            <n-input v-model:value="formModel.roleKey" placeholder="如: admin, common" />
          </n-form-item>
          <n-form-item label="显示排序" path="roleSort">
            <n-input-number v-model:value="formModel.roleSort" :min="0" style="width: 100%" />
          </n-form-item>
          <n-form-item label="状态">
            <n-radio-group v-model:value="formModel.status">
              <n-radio value="0">正常</n-radio>
              <n-radio value="1">停用</n-radio>
            </n-radio-group>
          </n-form-item>

          <n-form-item label="菜单权限">
            <div class="tree-wrapper">
              <n-text depth="3">请同时勾选上级菜单。分类、标签、友链的新增权限也允许修改。</n-text>
              <n-tree
                  block-line
                  checkable
                  :cascade="false"
                  expand-on-click
                  :data="menuOptions"
                  key-field="id"
                  label-field="menuName"
                  children-field="children"
                  :checked-keys="formModel.menuIds"
                  @update:checked-keys="handleCheckedKeys"
                  style="max-height: 400px; overflow-y: auto"
              />
            </div>
          </n-form-item>

          <n-form-item label="备注">
            <n-input v-model:value="formModel.remark" type="textarea" placeholder="请输入内容" />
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
import { ref, onMounted, reactive, h } from 'vue'
import {
  useMessage, useDialog, NSwitch, NButton, NSpace, NIcon,
  type FormInst, type FormRules, type DataTableColumns
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline } from '@vicons/ionicons5'
import { listRoleApi, getRoleApi, addRoleApi, updateRoleApi, deleteRoleApi, changeRoleStatusApi, type Role, type RoleForm } from '@/api/system/role'
import { treeSelectMenuApi } from '@/api/system/menu'

const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()

// 数据定义
const loading = ref(false)
const submitLoading = ref(false)
const roleList = ref<Role[]>([])
const menuOptions = ref<any[]>([])
const queryParams = reactive({ pageNum: 1, pageSize: 10, roleName: undefined, status: undefined })
const statusOptions = [{ label: '正常', value: '0' }, { label: '停用', value: '1' }]

const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.pageNum = 1; queryParams.pageSize = size; getList() }
})

// 获取列表
const getList = async () => {
  loading.value = true
  try {
    const res = await listRoleApi(queryParams)
    if (res.code === 200) {
      roleList.value = res.data.rows
      pagination.itemCount = Number(res.data.total)
    }
  } finally { loading.value = false }
}

// 菜单树加载
const getMenuTree = async () => {
  const res = await treeSelectMenuApi()
  if (res.code === 200) menuOptions.value = res.data
}

// 状态切换
const handleStatusChange = async (row: Role, val: boolean) => {
  const status = val ? '0' : '1'
  dialog.warning({
    title: '提示', content: `确认${val ? '启用' : '停用'}角色 "${row.roleName}" 吗？`,
    onPositiveClick: async () => {
      const res = await changeRoleStatusApi({ id: row.id, status })
      if (res.code === 200) { message.success('修改成功'); row.status = status }
    }
  })
}

// 表格列定义
const columns: DataTableColumns<Role> = [
  { title: '编号', key: 'id', width: 80, align: 'center' },
  { title: '角色名称', key: 'roleName', minWidth: 120 },
  { title: '权限字符', key: 'roleKey', minWidth: 120 },
  { title: '排序', key: 'roleSort', width: 80, align: 'center' },
  {
    title: '状态', key: 'status', width: 100, align: 'center',
    render: (row) => h(NSwitch, { disabled: !can('system:role:edit'), value: row.status === '0', onUpdateValue: (val: boolean) => handleStatusChange(row, val) })
  },
  { title: '创建时间', key: 'createTime', width: 170 },
  {
    title: '操作', key: 'actions', width: 160, align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('system:role:edit') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('system:role:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])
  }
]

// 表单逻辑
const showDrawer = ref(false)
const drawerTitle = ref('')
const formRef = ref<FormInst | null>(null)
const initForm = (): RoleForm => ({ roleName: '', roleKey: '', roleSort: 0, status: '0', remark: '', menuIds: [] })
const formModel = ref<RoleForm>(initForm())
const rules: FormRules = {
  roleName: { required: true, message: '角色名称不能为空', trigger: 'blur' },
  roleKey: { required: true, message: '权限字符不能为空', trigger: 'blur' }
}

const handleQuery = () => { pagination.page = 1; queryParams.pageNum = 1; getList() }
const resetQuery = () => { Object.assign(queryParams, { pageNum: 1, roleName: undefined, status: undefined }); handleQuery() }

const handleCheckedKeys = (keys: Array<string | number>) => {
  formModel.value.menuIds = keys as number[]
}

const handleAdd = () => {
  formModel.value = initForm(); drawerTitle.value = '新增角色'; getMenuTree(); showDrawer.value = true
}

const handleEdit = async (row: Role) => {
  formModel.value = initForm(); drawerTitle.value = '修改角色'; showDrawer.value = true
  await getMenuTree()
  const res = await getRoleApi(row.id)
  if (res.code === 200) formModel.value = res.data
}

const submitForm = (e: MouseEvent) => {
  e.preventDefault()
  formRef.value?.validate(async (errors) => {
    if (!errors) {
      submitLoading.value = true
      try {
        formModel.value.id !== undefined ? await updateRoleApi(formModel.value) : await addRoleApi(formModel.value)
        message.success('操作成功'); showDrawer.value = false; getList()
      } finally { submitLoading.value = false }
    }
  })
}

const handleDelete = (row: Role) => {
  dialog.error({
    title: '警告', content: `确认删除角色 "${row.roleName}" 吗？`, positiveText: '确定', negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteRoleApi(row.id.toString())
      if (res.code === 200) { message.success('删除成功'); getList() }
    }
  })
}

onMounted(() => getList())
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
.tree-wrapper {
  width: 100%;
  padding: 8px;
  border: 1px solid var(--n-border-color);
  border-radius: 8px;
  background-color: var(--n-input-color);
}
</style>