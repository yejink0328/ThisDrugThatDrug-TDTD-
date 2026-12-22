// 프론트 인증 API와 저장소
import axios from 'axios'

// 서비스 서버용 요청
const authClient = axios.create({
  baseURL: '/api/auth',
  withCredentials: true,
  timeout: 10000,
})

export function startKakaoLogin(remember = false) {
  const query = remember === true ? '?remember=true' : ''
  window.location.assign(`/api/auth/kakao${query}`)
}

export async function getLoginMember() {
  try {
    const { data } = await authClient.get('/me')
    return data
  } catch (error) {
    if (error.response?.status === 401) return null
    throw error
  }
}

export async function logout() {
  await authClient.post('/logout')
}

export async function updateDisplayName(displayName) {
  const { data } = await authClient.patch('/me', { displayName })
  return data
}

export async function withdrawAccount() {
  const { status } = await authClient.delete('/me', { timeout: 20000 })
  return status
}
