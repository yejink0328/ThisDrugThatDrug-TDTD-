//프론트 인증 aPI와 저장소
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getLoginMember, logout, updateDisplayName, withdrawAccount } from '@/api/authApi'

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

  async function saveDisplayName(displayName) {
    member.value = await updateDisplayName(displayName)
    return member.value
  }

  async function withdraw() {
    await withdrawAccount()
    member.value = null
  }

  return { member, isLoggedIn, refresh, signOut, saveDisplayName, withdraw }
})