import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'
// 自动导入
import AutoImport from 'unplugin-auto-import/vite'
// 自动注册组件
import Components from 'unplugin-vue-components/vite'

// Naive UI 解析器
import { NaiveUiResolver } from 'unplugin-vue-components/resolvers'
// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    // 自动导入 API（如 ref、computed）
    AutoImport({
      imports: ['vue'],
      dts: 'src/auto-imports.d.ts'
    }),

    // 自动导入组件（核心）
    Components({
      resolvers: [NaiveUiResolver()],
      dts: 'src/components.d.ts'
    }),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  server: {
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:' + (process.env.XBLOG_API_PORT || '8888'),
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '') // 这样你的 axios 请求 baseURL 填 /api 即可
      }
    }
  }
})
