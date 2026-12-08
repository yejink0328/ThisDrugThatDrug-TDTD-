import axios from 'axios'

// 개발 중에는 vite.config.js의 프록시('/api/drug')가 공공데이터포털로 전달합니다.
export const client = axios.create({
  baseURL: '/api/drug',
  timeout: 5000,
})