import axios from 'axios'

// 개발 중에는 vite.config.js의 프록시('/api')가 Spring Boot(localhost:8080)로 전달
export const client = axios.create({
  baseURL: '/api',
  timeout: 10000,
})