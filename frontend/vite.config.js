import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
    server: {
    proxy: {
      '/api/drug': {
        target: 'https://apis.data.go.kr',
        changeOrigin: true,
        rewrite: path =>
          path.replace(/^\/api\/drug/, '/1471000/DrbEasyDrugInfoService'),
      },
    },
  },
})
