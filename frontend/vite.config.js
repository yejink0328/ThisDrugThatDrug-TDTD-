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

  //server추가 - 다른 프로그램이 5173서버 사용시 실행 중단되도록함.

  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
    server: {
        port: 5173,
    strictPort: true,
    proxy: {
      '/api/drug': {
        target: 'https://apis.data.go.kr',
        changeOrigin: true,
        rewrite: path =>
          path.replace(/^\/api\/drug/, '/1471000/DrbEasyDrugInfoService'),
      },
      '/api/auth': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
