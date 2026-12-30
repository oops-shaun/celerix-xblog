<template>
  <div class="dashboard-container">
    <n-card :bordered="false" class="welcome-card">
      <div class="welcome-header">
        <n-avatar
            round
            :size="80"
            :src="userStore.userInfo?.avatar || 'https://07akioni.oss-cn-beijing.aliyuncs.com/07akioni.jpeg'"
            class="avatar-glow"
        />
        <div class="welcome-content">
          <h2 class="greeting">欢迎回来，{{ userStore.userInfo?.nickName || '管理员' }}</h2>

          <div class="info-grid">
            <div class="info-item">
              <span class="info-label">站点名称：</span>
              <div class="site-name-editor">
                <span class="site-name-text">{{ siteStats?.siteName || '个人博客' }}</span>
                <n-button v-if="userStore.can('system:settings:list') && (userStore.can('system:settings:query') || userStore.can('system:settings:edit'))" text type="primary" size="small" @click="$router.push({ name: 'settings' })">
                  <template #icon>
                    <n-icon><CreateOutline /></n-icon>
                  </template>
                  站点设置
                </n-button>
              </div>
            </div>

            <div class="info-item">
              <span class="info-label">当前角色：</span>
              <n-space :size="[8, 8]" wrap>
                <n-tag
                    v-for="role in displayRoles"
                    :key="role"
                    type="primary"
                    size="small"
                    round
                    strong
                >
                  {{ formatRole(role) }}
                </n-tag>
                <span v-if="displayRoles.length === 0" class="empty-hint">暂无角色</span>
              </n-space>
            </div>

            <div class="info-item">
              <span class="info-label">当前权限：</span>
              <n-space :size="[6, 6]" wrap>
                <n-tag
                    v-for="perm in displayPermissions"
                    :key="perm"
                    type="primary"
                    size="small"
                    ghost
                    class="perm-tag"
                >
                  {{ perm }}
                </n-tag>
                <span v-if="displayPermissions.length === 0" class="empty-hint">暂无权限</span>
              </n-space>
            </div>
          </div>
        </div>
      </div>
    </n-card>

    <n-grid :x-gap="20" :y-gap="20" cols="1 s:2 m:5" responsive="screen">
      <n-grid-item v-for="(stat, index) in statCards" :key="index">
        <n-card :bordered="false" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-title">{{ stat.title }}</div>
              <div class="stat-value">
                <n-number-animation :from="0" :to="stat.value" :active="true" />
                <span class="stat-unit" v-if="stat.unit">{{ stat.unit }}</span>
              </div>
            </div>
            <div class="stat-icon" :style="{ backgroundColor: stat.color + '15', color: stat.color }">
              <n-icon :component="stat.icon" size="28" />
            </div>
          </div>
        </n-card>
      </n-grid-item>
    </n-grid>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useUserStore } from '@/stores/modules/user'
import { getSiteInfoApi, type SiteInfo } from '@/api/site'
import { listRoleApi, type Role } from '@/api/system/role'
import {
  DocumentTextOutline,
  BarChartOutline,
  TimeOutline,
  PeopleOutline,
  TrendingUpOutline,
  CreateOutline // 引入编辑图标
} from '@vicons/ionicons5'

const userStore = useUserStore()
const siteStats = ref<SiteInfo | null>(null)
const systemRoles = ref<Role[]>([])

// ================= 🌟 核心改进：计算属性过滤空值 =================

/** 过滤后的角色列表：剔除 null, undefined, 以及空字符串 */
const displayRoles = computed(() => {
  return (userStore.roles || []).filter(r => r && r.trim() !== '')
})

/** 过滤后的权限列表：剔除无效的空标签 */
const displayPermissions = computed(() => {
  return (userStore.permissions || []).filter(p => p && p.trim() !== '')
})

// ================= 数据加载逻辑 =================

const fetchStats = async () => {
  try {
    const res = await getSiteInfoApi()
    siteStats.value = res.data
  } catch (err) {
    console.error('获取站点信息失败:', err)
  }
}

const fetchSystemRoles = async () => {
  try {
    const res = await listRoleApi({ pageNum: 1, pageSize: 100 })
    if (res.code === 200) {
      systemRoles.value = res.data.rows
    }
  } catch (err) {
    console.error('获取角色列表失败:', err)
  }
}

onMounted(() => {
  fetchStats()
  if (userStore.can('system:role:list')) fetchSystemRoles()
})

const formatRole = (roleKey: string) => {
  const found = systemRoles.value.find(item => item.roleKey === roleKey)
  return found ? found.roleName : roleKey
}

const statCards = computed(() => [
  { title: '文章总数', value: siteStats.value?.articleCount || 0, unit: '篇', icon: DocumentTextOutline, color: '#2080f0' },
  { title: '今日访问', value: siteStats.value?.todayViews || 0, unit: '次', icon: TrendingUpOutline, color: '#7030a0' },
  { title: '总访问量', value: siteStats.value?.totalViews || 0, unit: '次', icon: BarChartOutline, color: '#18a058' },
  { title: '注册用户', value: siteStats.value?.userCount || 0, unit: '位', icon: PeopleOutline, color: '#d03050' },
  { title: '运行时间', value: siteStats.value?.runningDays || 0, unit: '天', icon: TimeOutline, color: '#f0a020' }
])
</script>

<style scoped>
.dashboard-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.welcome-card {
  border-radius: 12px;
  background: var(--n-card-color);
  border: 1px solid var(--n-border-color);
  position: relative;
  overflow: hidden;
}

.welcome-card::after {
  content: '';
  position: absolute;
  top: -80px;
  right: -80px;
  width: 250px;
  height: 250px;
  border-radius: 50%;
  background: radial-gradient(circle, var(--n-primary-color-suppl) 0%, transparent 70%);
  opacity: 0.1;
  pointer-events: none;
}

.welcome-header {
  display: flex;
  align-items: center;
  gap: 24px;
}

.avatar-glow {
  box-shadow: 0 0 15px var(--n-primary-color-suppl);
  border: 2px solid var(--n-border-color);
  flex-shrink: 0;
}

.welcome-content {
  flex: 1;
  min-width: 0;
}

.greeting {
  margin: 0 0 16px 0;
  font-size: 22px;
  font-weight: 600;
  color: var(--n-text-color);
}

.info-grid {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.info-item {
  display: flex;
  align-items: flex-start;
  min-height: 28px;
}

.info-label {
  color: var(--n-text-color-3);
  font-size: 14px;
  line-height: 28px;
  width: 75px;
  flex-shrink: 0;
}

/* 站点名称编辑器 */
.site-name-editor {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  min-width: 0;
  width: 100%;
}

.site-name-text {
  font-weight: 600;
  font-size: 15px;
  color: var(--n-text-color);
  min-width: 0;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.perm-tag {
  border-color: var(--n-primary-color-suppl);
}

.empty-hint {
  color: var(--n-text-color-3);
  font-size: 13px;
  font-style: italic;
}

.stat-card {
  border-radius: 12px;
  border: 1px solid var(--n-border-color);
  background: var(--n-card-color);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.stat-card:hover {
  transform: translateY(-4px);
  border-color: var(--n-primary-color);
}

.stat-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.stat-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-title {
  font-size: 13px;
  color: var(--n-text-color-3);
}

.stat-value {
  font-size: 26px;
  font-weight: 700;
  color: var(--n-text-color);
  font-family: 'JetBrains Mono', monospace;
  display: flex;
  align-items: baseline;
}

.stat-unit {
  font-size: 12px;
  margin-left: 4px;
  color: var(--n-text-color-3);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: transform 0.3s ease;
}

.stat-card:hover .stat-icon {
  transform: scale(1.1) rotate(5deg);
}

/* 响应式优化 */
@media (max-width: 768px) {
  .welcome-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .info-item {
    flex-direction: column;
    gap: 6px;
  }

  .info-label {
    width: auto;
    line-height: normal;
  }

  .site-name-editor {
    width: 100%;
  }
}
</style>