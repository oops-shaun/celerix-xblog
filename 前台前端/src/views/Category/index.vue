<template>
  <div class="category-page">
    <n-card class="widget-card" :class="{ 'is-dark': themeStore.isDark }" :bordered="false" hoverable>
      <template #header>
        <div class="card-header-title">
          <n-icon :color="themeStore.primaryColor" size="24"><FolderOpenOutline /></n-icon>
          <span>全部分类</span>
        </div>
      </template>

      <n-spin :show="loading">
        <transition-group name="fade-slide" tag="div" class="category-list">
          <div
              v-for="cat in categoryList"
              :key="cat.id"
              class="category-item"
              @click="goToCategory(cat.id, cat.name)"
          >
            <div class="cat-left">
              <n-icon class="cat-icon"><FolderOutline /></n-icon>
              <span class="cat-name">{{ cat.name }}</span>
            </div>
            <div class="cat-right">
              <n-badge
                  :value="cat.articleCount || 0"
                  :color="themeStore.primaryColor"
                  show-zero
              />
            </div>
          </div>
        </transition-group>
        <n-empty v-if="!loading && categoryList.length === 0" description="暂无分类" class="empty-state" />
      </n-spin>
    </n-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { FolderOpenOutline, FolderOutline } from '@vicons/ionicons5'
import { getAllCategoryNamesApi } from '@/api/category'
import { useThemeStore } from '@/stores/modules/theme'

const router = useRouter()
const themeStore = useThemeStore()
const loading = ref(true)
const categoryList = ref<any[]>([])

const fetchCategories = async () => {
  loading.value = true
  try {
    const res = await getAllCategoryNamesApi()
    if (res.code === 200) {
      categoryList.value = res.data || []
    }
  } catch (error) {
    console.error('获取分类列表失败:', error)
  } finally {
    loading.value = false
  }
}
const goToCategory = (id: number, name: string) => {
  router.push({
    path: `/category/${id}`, // 路径上只暴露 ID
    state: { name: name } // 名字藏在 state 里带给目标页
  }).then(() => {
    document.querySelector('.n-layout-scroll-container')?.scrollTo({ top: 0, behavior: 'smooth' })
  })
}

onMounted(() => fetchCategories())
</script>

<style scoped>
.category-page {
  width: 100%;
}

.widget-card {
  border-radius: 12px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  padding: 10px;
}
.widget-card.is-dark {
  box-shadow: none;
  border: 1px solid var(--n-border-color);
}

.card-header-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: bold;
  font-size: 1.25rem;
  line-height: 1;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-top: 10px;
}

.category-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 20px;
  border-radius: 8px;
  background-color: rgba(136, 136, 136, 0.05);
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.category-item:hover {
  background-color: rgba(136, 136, 136, 0.1);
  border-color: v-bind('themeStore.primaryColor');
  transform: translateX(6px);
}

.cat-left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  overflow: hidden;
}

.cat-icon {
  font-size: 20px;
  color: var(--n-text-color-3);
  transition: color 0.3s;
}

.category-item:hover .cat-icon {
  color: v-bind('themeStore.primaryColor');
}

.cat-name {
  font-size: 16px;
  font-weight: 500;
  color: var(--n-text-color);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: color 0.3s;
}

.category-item:hover .cat-name {
  color: v-bind('themeStore.primaryColor');
}

.empty-state {
  margin: 60px 0;
}

@media (max-width: 640px) {
  .cat-name {
    white-space: normal;
  }
}

@media (max-width: 480px) {
  .card-header-title {
    font-size: 1.05rem;
  }
  .category-item {
    padding: 12px 16px;
  }
  .cat-name {
    font-size: 14px;
  }
  .cat-icon {
    font-size: 18px;
  }
}
</style>