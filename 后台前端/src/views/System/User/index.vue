<template>
  <div class="app-container">
    <n-card :bordered="false" class="search-card">
      <n-form ref="queryRef" :model="queryParams" label-placement="left">
        <n-grid :x-gap="24" :y-gap="12" :cols="'1 s:2 m:3 l:4'" responsive="screen">
          <n-grid-item>
            <n-form-item label="用户名称" path="userName">
              <n-input v-model:value="queryParams.userName" placeholder="请输入用户名称" clearable @keyup.enter="handleQuery" />
            </n-form-item>
          </n-grid-item>

          <n-grid-item>
            <n-form-item label="账号状态" path="status">
              <n-select v-model:value="queryParams.status" :options="statusOptions" placeholder="全部状态" clearable @update:value="handleQuery" />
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
          <n-button v-if="can('system:user:add')" type="primary" @click="handleAdd">
            <template #icon><n-icon :component="AddOutline" /></template>新增用户
          </n-button>
          <n-button v-if="can('system:user:remove')" type="error" :disabled="checkedRowKeys.length === 0" @click="handleBatchDelete">
            <template #icon><n-icon :component="TrashOutline" /></template>批量删除
          </n-button>
        </n-space>
      </div>
      <n-data-table
          remote
          :columns="columns"
          :data="userList"
          :loading="loading"
          :row-key="(row: User) => row.id"
          :pagination="pagination"
          @update:checked-row-keys="handleCheck"
          :scroll-x="1300"
      />
    </n-card>

    <n-drawer v-model:show="showDrawer" :width="500" placement="right">
      <n-drawer-content :title="drawerTitle" closable>
        <n-form ref="formRef" :model="formModel" :rules="rules" label-placement="left" label-width="90px">

          <n-form-item label="用户头像">
            <n-space vertical align="center" style="width: 100%">
              <n-upload
                  action="#"
                  :custom-request="handleAvatarSelect"
                  :before-upload="handleBeforeUpload"
                  :show-file-list="false"
                  accept="image/png, image/jpeg"
                  :disabled="isUploading"
              >
                <div class="avatar-upload-wrapper">
                  <n-avatar
                      round
                      :size="80"
                      :src="localAvatarPreview || formModel.avatar || defaultAvatar"
                      :fallback-src="defaultAvatar"
                  />
                  <div class="avatar-mask" v-if="!isUploading">
                    <n-icon :component="CameraOutline" size="24" />
                  </div>
                  <div class="avatar-progress" v-if="isUploading">
                    <n-progress type="circle" :percentage="uploadPercentage" :show-indicator="false" status="success" style="width: 50px" />
                  </div>
                </div>
              </n-upload>
              <n-text depth="3" style="font-size: 12px">支持 JPG/PNG，小于 2MB</n-text>
            </n-space>
          </n-form-item>

          <n-grid :cols="1" :y-gap="8">
            <n-grid-item>
              <n-form-item label="用户昵称" path="nickName">
                <n-input v-model:value="formModel.nickName" placeholder="请输入用户昵称" />
              </n-form-item>
            </n-grid-item>
            <n-grid-item>
              <n-form-item label="用户名称" path="userName">
                <n-input v-model:value="formModel.userName" placeholder="登录账号" autocomplete="off" />
              </n-form-item>
            </n-grid-item>
            <n-grid-item v-if="formModel.id === undefined || isSuperAdmin || formModel.id === userStore.userInfo?.id">
              <n-form-item label="用户密码" path="password">
                <n-input v-model:value="formModel.password" type="password" show-password-on="click" autocomplete="new-password" :placeholder="formModel.id === undefined ? '请输入密码' : '留空则不修改密码'" />
              </n-form-item>
            </n-grid-item>

            <n-grid-item v-if="isSuperAdmin">
              <n-form-item label="分配角色" path="roleIds">
                <n-select
                    v-model:value="formModel.roleIds"
                    multiple
                    :options="roleOptions"
                    label-field="roleName"
                    value-field="id"
                    placeholder="请选择角色"
                    clearable
                />
              </n-form-item>
            </n-grid-item>

            <n-grid-item>
              <n-form-item label="手机号码" path="phonenumber">
                <n-input v-model:value="formModel.phonenumber" placeholder="手机号" />
              </n-form-item>
            </n-grid-item>
            <n-grid-item>
              <n-form-item label="状态">
                <n-radio-group v-model:value="formModel.status">
                  <n-radio value="0">正常</n-radio>
                  <n-radio value="1">停用</n-radio>
                </n-radio-group>
              </n-form-item>
            </n-grid-item>
          </n-grid>
        </n-form>

        <template #footer>
          <n-space justify="end">
            <n-button @click="showDrawer = false" :disabled="isUploading">取消</n-button>
            <n-button type="primary" :loading="submitLoading" :disabled="isUploading" @click="submitForm">确定</n-button>
          </n-space>
        </template>
      </n-drawer-content>
    </n-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, h, reactive, watch, computed } from 'vue'
import {
  NButton, NSpace, NIcon, NSwitch, useMessage, useDialog, NAvatar, NUpload, NText, NProgress, NSelect,
  type FormInst, type FormRules, type DataTableColumns, type DataTableRowKey, type UploadCustomRequestOptions, type UploadFileInfo
} from 'naive-ui'
import { SearchOutline, RefreshOutline, AddOutline, TrashOutline, CameraOutline, PersonOutline } from '@vicons/ionicons5'
import {
  listUserApi, getUserApi, addUserApi, updateUserApi, deleteUserApi, changeUserStatusApi, uploadAvatarApi,
  type User, type UserQuery, type UserForm
} from '@/api/system/user'
import { listRoleApi } from '@/api/system/role'
import { useUserStore } from '@/stores/modules/user'

const message = useMessage()
const dialog = useDialog()
const userStore = useUserStore()
const { can } = userStore
const isSuperAdmin = computed(() => userStore.isSuperAdmin)
const defaultAvatar = 'https://cdn.pixabay.com/photo/2015/10/05/22/37/blank-profile-picture-973460_1280.png'

const loading = ref(false)
const submitLoading = ref(false)
const showDrawer = ref(false)
const drawerTitle = ref('')
const formRef = ref<FormInst | null>(null)

const pendingAvatarFile = ref<File | null>(null)
const localAvatarPreview = ref<string>('')
const isUploading = ref(false)
const uploadPercentage = ref(0)
const roleOptions = ref<any[]>([])

const initForm = (): UserForm => ({
  id: undefined,
  userName: '',
  nickName: '',
  password: '',
  phonenumber: '',
  email: '',
  sex: '0',
  status: '0',
  avatar: '',
  roles: [],
  roleIds: []
})
const formModel = ref<UserForm>(initForm())

const userList = ref<User[]>([])
const checkedRowKeys = ref<DataTableRowKey[]>([])
const queryParams = ref<UserQuery>({ pageNum: 1, pageSize: 10, userName: undefined, status: undefined })
const statusOptions = [{ label: '正常', value: '0' }, { label: '停用', value: '1' }]

const pagination = reactive({
  page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 30, 50],
  onChange: (page: number) => { pagination.page = page; queryParams.value.pageNum = page; getList() },
  onUpdatePageSize: (size: number) => { pagination.pageSize = size; pagination.page = 1; queryParams.value.pageNum = 1; queryParams.value.pageSize = size; getList() }
})

const getList = async () => {
  loading.value = true
  try {
    const res = await listUserApi(queryParams.value)
    if (res.code === 200) { userList.value = res.data.rows; pagination.itemCount = Number(res.data.total) }
  } finally { loading.value = false }
}

const getRoleOptions = async () => {
  if (!isSuperAdmin.value) return
  const res = await listRoleApi({ pageNum: 1, pageSize: 1000, status: '0' })
  if (res.code === 200) { roleOptions.value = res.data.rows }
}

const handleQuery = () => { pagination.page = 1; queryParams.value.pageNum = 1; getList() }
const resetQuery = () => { queryParams.value = { pageNum: 1, pageSize: pagination.pageSize }; handleQuery() }
const handleCheck = (keys: DataTableRowKey[]) => { checkedRowKeys.value = keys }

const resetAvatarState = () => {
  pendingAvatarFile.value = null
  if (localAvatarPreview.value) { URL.revokeObjectURL(localAvatarPreview.value); localAvatarPreview.value = '' }
  isUploading.value = false; uploadPercentage.value = 0
}

watch(showDrawer, (val) => { if (!val) resetAvatarState() })

const handleBeforeUpload = (data: { file: UploadFileInfo }) => {
  const file = data.file.file
  if (!file) return false
  const isImg = ['image/jpeg', 'image/png'].includes(file.type)
  if (!isImg) { message.error('仅支持 JPG/PNG'); return false }
  if (file.size / 1024 / 1024 > 2) { message.error('不能超过 2MB'); return false }
  return true
}

const handleAvatarSelect = ({ file, onFinish }: UploadCustomRequestOptions) => {
  if (!file.file) return
  resetAvatarState()
  pendingAvatarFile.value = file.file
  localAvatarPreview.value = URL.createObjectURL(file.file)
  onFinish()
}

const submitForm = (e: MouseEvent) => {
  e.preventDefault()
  formRef.value?.validate(async (errors) => {
    if (errors) return
    submitLoading.value = true
    try {
      if (pendingAvatarFile.value) {
        if (!formModel.value.userName) {
          message.warning('请先填写“用户名称”再上传头像')
          submitLoading.value = false
          return
        }

        isUploading.value = true
        const formData = new FormData()
        formData.append('avatar', pendingAvatarFile.value)
        formData.append('userName', formModel.value.userName)

        const uploadRes = await uploadAvatarApi(formData, (ev) => {
          if (ev.total) uploadPercentage.value = Math.round((ev.loaded * 100) / ev.total)
        })
        if (uploadRes.code === 200) { formModel.value.avatar = uploadRes.data }
        else throw new Error('头像上传失败')
      }

      if (formModel.value.id !== undefined) {
        const { id, userName, nickName, email, phonenumber, status, sex, avatar, roleIds, password } = formModel.value
        const payload: Partial<UserForm> = { id, userName, nickName, email, phonenumber, status, sex, avatar, roleIds }
        if (password) {
          payload.password = password
        }
        await updateUserApi(payload)
      } else {
        await addUserApi(formModel.value)
      }
      message.success('保存成功'); showDrawer.value = false; getList()
    } catch (err: any) { message.error(err.message || '操作失败') }
    finally { submitLoading.value = false; isUploading.value = false }
  })
}

const handleAdd = () => {
  formModel.value = initForm()
  getRoleOptions()
  drawerTitle.value = '新增用户'
  showDrawer.value = true
}

const handleEdit = async (row: User) => {
  if (!isSuperAdmin.value && row.id !== userStore.userInfo?.id) {
    message.error('您只能修改自己的个人信息')
    return
  }
  formModel.value = initForm()
  drawerTitle.value = '修改用户'
  showDrawer.value = true
  getRoleOptions()
  try {
    const res = await getUserApi(row.id)
    if (res.code === 200) {
      const data = res.data
      if (data.roles && data.roles.length > 0) {
        data.roleIds = data.roles.map((item: any) => item.id)
      } else {
        data.roleIds = []
      }
      formModel.value = data
    }
  } catch { showDrawer.value = false }
}

const handleStatusChange = async (row: User, val: boolean) => {
  const status = val ? '0' : '1'
  dialog.warning({
    title: '提示', content: `确定${val ? '启用' : '停用'}用户 ${row.userName}？`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await changeUserStatusApi({ userId: row.id, status })
      if (res.code === 200) { message.success('修改成功'); row.status = status }
    }
  })
}

const handleDelete = (row: User) => {
  dialog.error({
    title: '确认删除',
    content: `确定删除用户 ${row.userName}？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteUserApi(row.id.toString())
      if (res.code === 200) { message.success('已删除'); getList() }
    }
  })
}

const handleBatchDelete = () => {
  dialog.error({
    title: '批量删除',
    content: `确定删除选中的 ${checkedRowKeys.value.length} 个用户吗？此操作无法撤销。`,
    positiveText: '确定',
    negativeText: '取消',
    onPositiveClick: async () => {
      const res = await deleteUserApi(checkedRowKeys.value.join(','))
      if (res.code === 200) { message.success('批量删除成功'); checkedRowKeys.value = []; getList() }
    }
  })
}

const rules: FormRules = {
  userName: { required: true, message: '账号必填' },
  nickName: { required: true, message: '昵称必填' },
  password: {
    validator: (rule, value) => {
      if (formModel.value.id === undefined && !value) {
        return new Error('新增用户时密码必填')
      }
      return true
    },
    trigger: ['blur', 'input']
  }
}

const columns: DataTableColumns<User> = [
  { type: 'selection' },
  { title: '头像', key: 'avatar', width: 80, align: 'center', render: (row) => h(NAvatar, { round: true, size: 'medium', src: row.avatar || defaultAvatar, renderFallback: () => h(NIcon, null, { default: () => h(PersonOutline) }) }) },
  { title: '账号', key: 'userName' },
  { title: '昵称', key: 'nickName' },
  { title: '状态', key: 'status', width: 100, align: 'center', render: (row) => h(NSwitch, { disabled: !can('system:user:edit'), value: row.status === '0', onUpdateValue: (v: boolean) => handleStatusChange(row, v) }) },
  { title: '最后登录IP', key: 'loginIp', width: 150, ellipsis: { tooltip: true } },
  { title: '最后登录时间', key: 'loginDate', width: 170 },
  { title: '创建时间', key: 'createTime', width: 180 },
  { title: '操作', key: 'actions', width: 160, align: 'center', render: (row) => h(NSpace, { justify: 'center' }, () => [
      (isSuperAdmin.value || row.id === userStore.userInfo?.id) && can('system:user:edit') && h(NButton, { size: 'small', quaternary: true, type: 'info', onClick: () => handleEdit(row) }, () => '修改'),
      can('system:user:remove') && h(NButton, { size: 'small', quaternary: true, type: 'error', onClick: () => handleDelete(row) }, () => '删除')
    ])}
]

onMounted(getList)
</script>

<style scoped>
.app-container { display: flex; flex-direction: column; gap: 16px; }
.search-card, .table-card { border-radius: 12px; border: 1px solid var(--n-border-color); background: var(--n-card-color); }
.table-toolbar { margin-bottom: 16px; }
.avatar-upload-wrapper { position: relative; width: 80px; height: 80px; cursor: pointer; border-radius: 50%; overflow: hidden; border: 2px dashed var(--n-border-color); transition: border-color 0.3s; }
.avatar-upload-wrapper:hover { border-color: var(--n-primary-color); }
.avatar-mask { position: absolute; inset: 0; background: rgba(0, 0, 0, 0.4); display: flex; align-items: center; justify-content: center; color: #fff; opacity: 0; transition: opacity 0.3s; }
.avatar-upload-wrapper:hover .avatar-mask { opacity: 1; }
.avatar-progress { position: absolute; inset: 0; background: var(--n-color-modal); opacity: 0.9; display: flex; align-items: center; justify-content: center; }
</style>