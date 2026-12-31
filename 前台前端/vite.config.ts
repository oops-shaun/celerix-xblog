import { readFileSync, writeFileSync } from 'node:fs'
import { resolve } from 'node:path'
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
    {
      name: 'xblog-site',
      apply: 'build',
      transformIndexHtml() {
        const token = process.env.XB_GOOGLE_SITE_VERIFICATION
        if (!token) return
        if (!/^[\w-]+$/.test(token)) throw new Error('XB_GOOGLE_SITE_VERIFICATION 格式不正确')
        return [{ tag: 'meta', attrs: { name: 'google-site-verification', content: token } }]
      },
      writeBundle({ dir }) {
        const site = process.env.XB_SITE_URL
        if (!site) return
        if (!/^https?:\/\//.test(site) || new URL(site).origin !== site) {
          throw new Error('XB_SITE_URL 应为完整站点地址，不含路径或末尾斜杠')
        }
        const robots = resolve(dir!, 'robots.txt')
        const content = readFileSync(robots, 'utf8')
        writeFileSync(robots, content.replace(/^Sitemap: .*$/m, 'Sitemap: ' + site + '/sitemap.xml'))
      },
    },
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
