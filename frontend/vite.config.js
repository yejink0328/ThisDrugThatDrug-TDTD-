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
      // 모든 /api 요청(약 검색·조회, 병용 판정, 로그인)은 Spring Boot로 전달.
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
