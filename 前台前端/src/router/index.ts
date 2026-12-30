// src/router/index.ts
import { createRouter, createWebHistory } from 'vue-router'
import routes from '@/router/routes'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

router.beforeEach((to, from, next) => {
  if (to.path !== from.path) {
    (window as any).$loadingBar?.start()
  }
  next()
})

router.afterEach(() => {
  (window as any).$loadingBar?.finish()
})

router.onError(() => {
  (window as any).$loadingBar?.error()
})

export default router