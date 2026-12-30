<template>
</template>

<script setup lang="ts">
import { useLoadingBar, useMessage, useDialog } from 'naive-ui'

// 挂载到 window 对象上，供非 Vue 组件环境（如 router, axios）安全调用
  ;(window as any).$loadingBar = useLoadingBar();
;(window as any).$message = useMessage();
;(window as any).$dialog = useDialog();
</script>