//프론트 인증 aPI와 저장소
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getLoginMember, logout, updateDisplayName, withdrawAccount } from '@/api/authApi'

export const useAuthStore = defineStore('auth', () => {
  const member = ref(null)
  const isLoggedIn = computed(() => member.value !== null)
  let requestVersion = 0

  // 서버 세션으로 로그인 상태 복원
  async function refresh() {
    const version = ++requestVersion
    try {
      const current = await getLoginMember()
      if (version === requestVersion) member.value = current
    } catch (error) {
      if (version === requestVersion) member.value = null
      throw error
    }
    return member.value
  }

  async function signOut() {
    requestVersion++
    await logout()
    requestVersion++
    member.value = null
  }

  async function saveDisplayName(displayName) {
    member.value = await updateDisplayName(displayName)
    return member.value
  }

  async function withdraw() {
    requestVersion++
    await withdrawAccount()
    requestVersion++
    member.value = null
  }

  return { member, isLoggedIn, refresh, signOut, saveDisplayName, withdraw }
})
