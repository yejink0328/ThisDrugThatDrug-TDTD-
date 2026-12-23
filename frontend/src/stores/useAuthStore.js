//프론트 인증 aPI와 저장소
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { getLoginMember, logout, updateDisplayName, withdrawAccount } from '@/api/authApi'

export const useAuthStore = defineStore('auth', () => {
  const member = ref(null)
  const isLoggedIn = computed(() => member.value !== null)
  let requestVersion = 0

  const key = 'tdtd.logoutPending'
  function pending() {
    try { return window.localStorage.getItem(key) === '1' }
    catch { return false }
  }
  const logoutRequired = ref(pending())
  const signingOut = ref(false)
  let inFlight

  function markLogout(value) {
    logoutRequired.value = value
    try {
      if (value) window.localStorage.setItem(key, '1')
      else window.localStorage.removeItem(key)
    } catch { /* 저장소 차단 시 현재 탭에서만 복원 차단 */ }
  }

  // 서버 세션으로 로그인 상태 복원
  async function refresh() {
    if (logoutRequired.value || pending()) {
      await signOut()
      return null
    }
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

  function signOut() {
    if (inFlight) return inFlight
    requestVersion++
    member.value = null
    markLogout(true)
    signingOut.value = true
    inFlight = logout().then(() => markLogout(false)).finally(() => {
      signingOut.value = false
      inFlight = null
    })
    return inFlight
  }

  async function saveDisplayName(displayName) {
    const version = requestVersion
    const updated = await updateDisplayName(displayName)
    if (version === requestVersion && member.value) member.value = updated
    return member.value
  }

  async function withdraw() {
    requestVersion++
    const status = await withdrawAccount()
    requestVersion++
    member.value = null
    return status
  }

  return { member, logoutRequired, signingOut, isLoggedIn, refresh, signOut, saveDisplayName, withdraw }
})
