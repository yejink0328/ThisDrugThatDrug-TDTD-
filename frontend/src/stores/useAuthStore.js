//프론트 인증 aPI와 저장소
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getLoginMember, logout } from '@/api/authApi'

export const useAuthStore = defineStore('auth', () => {
  const member = ref(null)
  const isLoggedIn = computed(() => member.value !== null)

  // 서버 세션으로 로그인 상태 복원
  async function refresh() {
    member.value = await getLoginMember()
    return member.value
  }

  async function signOut() {
    await logout()
    member.value = null
  }

  return { member, isLoggedIn, refresh, signOut }
})