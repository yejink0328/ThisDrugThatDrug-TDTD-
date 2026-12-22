import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { useAuthStore } from '@/stores/useAuthStore'
import { getSavedCombinations, createSavedCombination, deleteSavedCombination } from '@/api/savedApi'

export const useSavedStore = defineStore('saved-medicines', () => {
  const auth = useAuthStore()
  const records = ref([])
  const loading = ref(false)
  const failed = ref(false)
  let generation = 0
  let listRequest = 0

  // 소유자를 알 수 없는 과거 기록은 어느 계정에도 이전하지 않습니다.
  try { localStorage.removeItem('tdtd.saved-medicines.v1') } catch { /* 저장소 접근 불가 */ }

  function reset() {
    generation++
    listRequest++
    records.value = []
    loading.value = false
    failed.value = false
  }

  function handleError(error, version) {
    if (version === generation && error.response?.status === 401) auth.member = null
  }

  async function fetchRecords() {
    if (!auth.isLoggedIn) return
    const version = generation
    const request = ++listRequest
    loading.value = true
    failed.value = false
    try {
      const data = await getSavedCombinations()
      if (version === generation && request === listRequest) records.value = data
    } catch (error) {
      handleError(error, version)
      if (version === generation && request === listRequest) failed.value = true
    } finally {
      if (version === generation && request === listRequest) loading.value = false
    }
  }

  watch(() => auth.member?.memberId, () => {
    reset()
    if (auth.isLoggedIn) void fetchRecords()
  }, { immediate: true, flush: 'sync' })

  async function addRecord(medicines, name = '') {
    if (!auth.isLoggedIn) return 'unauthorized'
    if (!medicines.length) return 'empty'
    const version = generation
    try {
      await createSavedCombination({ name: name.trim(), drugIds: medicines.map(m => m.id) })
      if (version !== generation) return 'cancelled'
      await fetchRecords()
      return version === generation ? 'added' : 'cancelled'
    } catch (error) {
      if (version !== generation) return 'cancelled'
      handleError(error, version)
      if (error.response?.status === 401) return 'unauthorized'
      if (error.response?.status === 409) return 'duplicate'
      throw error
    }
  }

  async function removeRecord(id) {
    if (!auth.isLoggedIn) return false
    const version = generation
    try {
      await deleteSavedCombination(id)
      if (version !== generation) return false
      await fetchRecords()
      return version === generation
    } catch (error) {
      if (version !== generation) return false
      handleError(error, version)
      throw error
    }
  }

  return { records, loading, failed, reset, fetchRecords, addRecord, removeRecord }
})
