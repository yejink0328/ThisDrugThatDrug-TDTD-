import { defineStore } from 'pinia'
import { ref, watch } from 'vue'
import { useAuthStore } from '@/stores/useAuthStore'
import {
  getSavedCombinations,
  createSavedCombination,
  deleteSavedCombination,
} from '@/api/savedApi'

export const useSavedStore = defineStore('saved-medicines', () => {
  const auth = useAuthStore()
  const records = ref([])
  const loading = ref(false)
  const failed = ref(false)

  let generation = 0
  let listRequest = 0

  // 소유자를 알 수 없는 과거 저장 기록 제거
  try {
    localStorage.removeItem('tdtd.saved-medicines.v1')
  } catch {
    // 브라우저 저장소 접근 불가
  }

  // 회원 변경 시 기존 저장 내역 초기화
  function reset() {
    generation++
    listRequest++
    records.value = []
    loading.value = false
    failed.value = false
  }

  // 세션 만료 처리
  function handleError(error, version) {
    if (version === generation && error.response?.status === 401) {
      auth.member = null
    }
  }

  // 회원별 저장 조합 목록 조회
  async function fetchRecords() {
    if (!auth.isLoggedIn) return

    const version = generation
    const request = ++listRequest

    loading.value = true
    failed.value = false

    try {
      const data = await getSavedCombinations()

      if (version === generation && request === listRequest) {
        records.value = data
      }
    } catch (error) {
      handleError(error, version)

      if (version === generation && request === listRequest) {
        failed.value = true
      }
    } finally {
      if (version === generation && request === listRequest) {
        loading.value = false
      }
    }
  }

  // 로그인, 로그아웃 및 계정 변경 감지
  watch(
    () => auth.member?.memberId,
    () => {
      reset()

      if (auth.isLoggedIn) {
        void fetchRecords()
      }
    },
    { immediate: true, flush: 'sync' },
  )

  // 현재 복용약 조합 저장
  async function addRecord(medicines, name = '') {
    if (!auth.isLoggedIn) return 'unauthorized'
    if (!medicines.length) return 'empty'

    const version = generation

    try {
      const result = await createSavedCombination({
        name: name.trim(),
        drugIds: medicines.map(m => m.id),
      })

      // 저장 처리 중 회원이 변경되면 응답 무시
      if (version !== generation) return 'cancelled'

      // 이미 저장된 동일한 조합
      if (result.alreadySaved === true) {
        return 'alreadySaved'
      }

      // 신규 저장 완료 후 목록 갱신
      await fetchRecords()

      return version === generation ? 'added' : 'cancelled'
    } catch (error) {
      if (version !== generation) return 'cancelled'

      handleError(error, version)

      if (error.response?.status === 401) {
        return 'unauthorized'
      }

      if (error.response?.status === 409) {
        const code = error.response?.data?.code

        if (code === 'NAME') {
          return 'duplicateName'
        }

        if (code === 'COMPOSITION') {
          return 'duplicateComposition'
        }

        return 'duplicate'
      }

      throw error
    }
  }

  // 저장한 약 조합 삭제
  async function removeRecord(id) {
    if (!auth.isLoggedIn) return false

    const version = generation

    try {
      await deleteSavedCombination(id)

      if (version !== generation) return false

      // 삭제 이전에 시작한 목록 조회 응답 무효화
      listRequest++
      // 전체 목록과 사이드바에서 삭제된 조합 제거
      records.value = records.value.filter(
        record => String(record.id) !== String(id),
      )

      loading.value = false
      await fetchRecords()

      return version === generation
    } catch (error) {
      if (version !== generation) return false

      handleError(error, version)
      throw error
    }
  }

  return {
    records,
    loading,
    failed,
    reset,
    fetchRecords,
    addRecord,
    removeRecord,
  }
})