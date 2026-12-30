<script setup lang="ts">
import { useSiteStore } from '@/stores/modules/site'

const siteStore = useSiteStore()
const currentYear = new Date().getFullYear()
</script>

<template>
  <footer class="footer-wrapper">
    <div class="footer-content">
      <p v-if="siteStore.siteInfo.footerText">{{ siteStore.siteInfo.footerText }}</p>
      <p v-else>&copy; {{ currentYear }} {{ siteStore.siteInfo.siteName || '个人博客' }}. All Rights Reserved.</p>
      <p v-if="siteStore.siteInfo.icpNumber">
        <a href="https://beian.miit.gov.cn/" target="_blank" class="beian-link">{{ siteStore.siteInfo.icpNumber }}</a>
      </p>
      <p>
        Powered by <a href="https://vuejs.org/" target="_blank" class="beian-link">Vue 3</a> & <a href="https://spring.io/projects/spring-boot" target="_blank" class="beian-link">Spring Boot</a>
      </p>
    </div>
  </footer>
</template>

<style scoped>
.footer-wrapper {
  width: 100%;
  padding: 24px 0;
  /* margin-top: auto 能确保在页面内容很少时，Footer 依然乖乖待在最底部 */
  margin-top: auto;
  background-color: transparent;
  color: #888;
  font-size: 14px;
  text-align: center;
}

.footer-content p {
  margin: 6px 0;
  letter-spacing: 0.5px;
}

.divider {
  margin: 0 8px;
  color: #ccc;
}

.beian-link {
  color: #888;
  text-decoration: none;
  transition: color 0.3s;
}

.beian-link:hover {
  color: #18a058;
}

@media (max-width: 480px) {
  .footer-wrapper {
    font-size: 12px;
    padding: 16px 0;
  }
  .footer-content p {
    margin: 4px 0;
  }
}
</style>