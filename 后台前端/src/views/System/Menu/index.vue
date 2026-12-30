<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form ref="queryRef" :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="菜单名称" path="menuName">
              <n-input
                  v-model:value="queryParams.menuName"
                  placeholder="请输入菜单名称"
                  clearable
                  @update:value="handleInputQuery"
              />
            </n-form-item>
          </n-grid-item>
          <n-grid-item>
            <n-form-item label="状态" path="status">
              <n-select
                  v-model:value="queryParams.status"
                  :options="statusOptions"
                  placeholder="菜单状态"
                  clearable
                  @update:value="handleQuery"
              />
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
        <n-button v-if="can('system:menu:add')" type="primary" @click="handleAdd()">
          <template #icon><n-icon :component="AddOutline" /></template>新增菜单
        </n-button>
      </div>

      <n-data-table
          :columns="columns"
          :data="menuList"
          :loading="loading"
          :row-key="(row: Menu) => row.id"
          :default-expand-all="false"
          children-field="children"
          :indent="20"
          :scroll-x="1200"
          class="admin-table"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="600" placement="right">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form
            ref="formRef"
            :model="formModel"
            :rules="rules"
            label-placement="left"
            label-width="100px"
            require-mark-placement="right-hanging"
        >
          <n-form-item label="上级菜单" path="parentId">
            <n-tree-select
                v-model:value="formModel.parentId"
                :options="menuOptions"
                key-field="id"
                label-field="menuName"
                children-field="children"
                placeholder="选择上级菜单"
                clearable
                default-expand-all
            />
          </n-form-item>

          <n-form-item label="菜单类型" path="menuType">
            <n-radio-group v-model:value="formModel.menuType">
              <n-radio-button value="M">目录</n-radio-button>
              <n-radio-button value="C">菜单</n-radio-button>
              <n-radio-button value="F">按钮</n-radio-button>
            </n-radio-group>
          </n-form-item>

          <n-form-item label="菜单图标" path="icon" v-if="formModel.menuType !== 'F'">
            <n-popover trigger="click" placement="bottom-start" :width="420" scrollable>
              <template #trigger>
                <n-input v-model:value="formModel.icon" placeholder="点击选择图标" readonly style="cursor: pointer;">
                  <template #prefix>
                    <n-icon v-if="formModel.icon" :component="getIconComponent(formModel.icon)" />
                    <n-icon v-else :component="SearchOutline" />
                  </template>
                </n-input>
              </template>
              <div class="icon-picker-panel">
                <n-input v-model:value="iconSearchText" placeholder="搜索图标名称..." clearable class="mb-10" />
                <div class="icon-grid-container">
                  <div
                      v-for="name in filteredIcons" :key="name"
                      class="icon-item" :class="{ active: formModel.icon === name }"
                      @click="selectIcon(name)"
                  >
                    <n-icon :component="getIconComponent(name)" size="22" />
                    <span class="icon-name" :title="name">{{ name }}</span>
                  </div>
                  <n-empty v-if="filteredIcons.length === 0" description="未找到匹配图标" />
                </div>
              </div>
            </n-popover>
          </n-form-item>

          <n-grid :cols="2" :x-gap="24">
            <n-grid-item>
              <n-form-item label="菜单名称" path="menuName">
                <n-input v-model:value="formModel.menuName" placeholder="请输入菜单名称" clearable />
              </n-form-item>
            </n-grid-item>
            <n-grid-item>
              <n-form-item label="显示排序" path="orderNum">
                <n-input-number v-model:value="formModel.orderNum" :min="0" style="width: 100%" />
              </n-form-item>
            </n-grid-item>
          </n-grid>

          <n-form-item label="路由地址" path="path" v-if="formModel.menuType !== 'F'">
            <n-input v-model:value="formModel.path" placeholder="请输入路由地址" clearable />
          </n-form-item>

          <n-form-item label="组件路径" path="component" v-if="formModel.menuType === 'C'">
            <n-input v-model:value="formModel.component" placeholder="请输入组件路径" clearable />
          </n-form-item>

          <n-form-item label="权限字符" path="perms" v-if="formModel.menuType !== 'M'">
            <n-input v-model:value="formModel.perms" placeholder="请输入权限标识" clearable />
          </n-form-item>

          <n-grid :cols="2" :x-gap="24">
            <n-grid-item>
              <n-form-item label="菜单状态" path="status">
                <n-radio-group v-model:value="formModel.status">
                  <n-radio value="0">正常</n-radio>
                  <n-radio value="1">停用</n-radio>
                </n-radio-group>
              </n-form-item>
            </n-grid-item>
            <n-grid-item v-if="formModel.menuType !== 'F'">
              <n-form-item label="显示状态" path="visible">
                <n-radio-group v-model:value="formModel.visible">
                  <n-radio value="0">显示</n-radio>
                  <n-radio value="1">隐藏</n-radio>
                </n-radio-group>
              </n-form-item>
            </n-grid-item>
          </n-grid>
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
import { ref, onMounted, h, computed } from 'vue'
import {
  NButton, NTag, NSpace, NIcon, useMessage, useDialog,
  type FormInst, type FormRules, type DataTableColumns
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, AppsOutline } from '@vicons/ionicons5'
import * as Icons from '@vicons/ionicons5'
import { listMenuApi, treeSelectMenuApi, getMenuApi, addMenuApi, updateMenuApi, deleteMenuApi, type Menu, type MenuForm } from '@/api/system/menu'

const { can } = useUserStore()
const message = useMessage()
const dialog = useDialog()

// 数据定义
const loading = ref(false)
const submitLoading = ref(false)
const menuList = ref<Menu[]>([])
const menuOptions = ref<any[]>([])
const iconSearchText = ref('')
const allIconNames = Object.keys(Icons).filter(key => key !== 'default')

// 搜索逻辑
const filteredIcons = computed(() => {
  const search = iconSearchText.value.toLowerCase()
  const result = search ? allIconNames.filter(n => n.toLowerCase().includes(search)) : allIconNames
  return result.slice(0, 100) // 限制100个防止首屏加载卡顿
})

const getIconComponent = (name: string) => (Icons as any)[name] || AppsOutline
const selectIcon = (name: string) => { formModel.value.icon = name }

const queryParams = ref({ menuName: undefined, status: undefined })
const statusOptions = [{ label: '正常', value: '0' }, { label: '停用', value: '1' }]

// 查询逻辑
let searchTimer: number | null = null
const handleInputQuery = () => {
  if (searchTimer) window.clearTimeout(searchTimer)
  searchTimer = window.setTimeout(() => getList(), 300)
}
const handleQuery = () => getList()
const resetQuery = () => { queryParams.value = { menuName: undefined, status: undefined }; getList() }

const getList = async () => {
  loading.value = true
  try {
    const res = await listMenuApi(queryParams.value)
    if (res.code === 200) menuList.value = handleTree(res.data)
  } finally { loading.value = false }
}

/**
 * 构造树形结构：排序数字从小到大排列
 */
const handleTree = (data: any[]) => {
  if (!data || data.length === 0) return []
  const childrenListMap: any = {}, nodeIds: any = {}, tree: any[] = []

  for (const d of data) {
    const pId = d.parentId
    if (!childrenListMap[pId]) childrenListMap[pId] = []
    nodeIds[d.id] = d
    childrenListMap[pId].push(d)
  }

  for (const d of data) {
    if (!nodeIds[d.parentId]) tree.push(d)
  }

  // 1. 顶级节点从小到大排列
  tree.sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))

  const adapt = (o: any) => {
    const children = childrenListMap[o.id]
    if (children && children.length > 0) {
      // 2. 子节点从小到大排列
      o.children = children.sort((a: any, b: any) => (a.orderNum || 0) - (b.orderNum || 0))
      o.children.forEach((c: any) => adapt(c))
    } else {
      delete o.children
    }
  }

  tree.forEach(t => adapt(t))
  return tree
}

// 表格配置
const columns: DataTableColumns<Menu> = [
  { title: '菜单名称', key: 'menuName', minWidth: 200 },
  { title: '图标', key: 'icon', width: 80, align: 'center', render: (row) => h(NIcon, { size: 20, component: getIconComponent(row.icon || '') }) },
  { title: '排序', key: 'orderNum', width: 80, align: 'center' },
  { title: '权限标识', key: 'perms', ellipsis: true },
  { title: '组件路径', key: 'component', ellipsis: true },
  {
    title: '状态', key: 'status', width: 100, align: 'center',
    render: (row) => {
      let type: 'success' | 'error' | 'warning' | 'default' = row.status === '0' ? 'success' : 'error'
      return h(NTag, { type, size: 'small', round: true, ghost: true }, { default: () => (row.status === '0' ? '正常' : '停用') })
    }
  },
  {
    title: '操作', key: 'actions', width: 240, align: 'center',
    render: (row) => h(NSpace, { justify: 'center' }, () => [
      can('system:menu:edit') && h(NButton, { size: 'small', type: 'info', ghost: true, onClick: () => handleEdit(row) }, () => '修改'),
      can('system:menu:add') && h(NButton, { size: 'small', type: 'primary', ghost: true, onClick: () => handleAdd(row) }, () => '新增'),
      can('system:menu:remove') && h(NButton, { size: 'small', type: 'error', ghost: true, onClick: () => handleDelete(row) }, () => '删除')
    ])
  }
]

// 表单逻辑
const showDrawer = ref(false)
const drawerTitle = ref('')
const formRef = ref<FormInst | null>(null)
const initForm = (): MenuForm => ({ id: undefined, parentId: 0, menuName: '', icon: '', menuType: 'M', orderNum: 0, isFrame: 1, visible: '0', status: '0', path: '', component: '', perms: '' })
const formModel = ref<MenuForm>(initForm())

const rules: FormRules = {
  menuName: { required: true, message: '菜单名称不能为空', trigger: 'blur' },
  orderNum: { type: 'number', required: true, message: '排序必须为数字', trigger: ['blur', 'change'] },
  path: { required: true, message: '路由地址不能为空', trigger: 'blur' }
}

const getTreeSelect = async () => {
  const res = await treeSelectMenuApi()
  if (res.code === 200) menuOptions.value = [{ id: 0, menuName: '主类目', children: res.data }]
}

const handleAdd = (row?: Menu) => {
  formModel.value = initForm()
  formModel.value.parentId = row?.id || 0
  getTreeSelect(); drawerTitle.value = '新增菜单'; showDrawer.value = true
}

const handleEdit = async (row: Menu) => {
  formModel.value = initForm(); await getTreeSelect(); drawerTitle.value = '修改菜单'; showDrawer.value = true
  try {
    const res = await getMenuApi(row.id)
    if (res.code === 200) formModel.value = res.data
  } catch { showDrawer.value = false }
}

const submitForm = (e: MouseEvent) => {
  e.preventDefault()
  formRef.value?.validate(async (errors) => {
    if (!errors) {
      submitLoading.value = true
      try {
        formModel.value.id !== undefined ? await updateMenuApi(formModel.value) : await addMenuApi(formModel.value)
        message.success('操作成功'); showDrawer.value = false; getList()
      } finally { submitLoading.value = false }
    }
  })
}

const handleDelete = (row: Menu) => {
  dialog.error({
    title: '警告', content: `确认删除"${row.menuName}"吗？`, positiveText: '确定', negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteMenuApi(row.id)
      if (res.code === 200) { message.success('删除成功'); getList() }
    }
  })
}

onMounted(() => getList())
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; display: flex; justify-content: space-between; }

/* 图标选择器样式优化 */
.icon-picker-panel { padding: 4px; }
.icon-grid-container {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(80px, 1fr));
  gap: 8px;
  max-height: 280px;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 8px;
}
.icon-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 10px 4px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
  border: 1px solid transparent;
}
.icon-item:hover, .icon-item.active {
  background-color: var(--n-primary-color-suppl);
  color: var(--n-primary-color);
}
.icon-item.active {
  border-color: var(--n-primary-color);
}
.icon-name {
  font-size: 11px;
  margin-top: 6px;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mb-10 { margin-bottom: 10px; }
</style>