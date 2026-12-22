import { defineStore } from 'pinia'
import { computed, ref } from 'vue'

export const useMedStore = defineStore('med', () => {
  // 현재 복용 중인 약 목록
  const currentMeds = ref([])

  // 비교할 약
  const candidate = ref(null)
  // 비교할 약을 더하려는 이유(새로 생긴 증상). 선택 입력이고 AI 설명·질문에 함께 보냅니다.
  const SYMPTOM_MAX = 200
  const symptom = ref('')

  // 회원 변경 전후의 요청과 화면 상태를 구분합니다.
  const sessionVersion = ref(0)

  // 복용 중인 약과 비교할 약이 모두 있어야 조회 가능
  const canCheck = computed(
    () => currentMeds.value.length > 0 && candidate.value !== null,
  )

  // 현재 복용약 추가
  function addCurrent(drug) {
    if (currentMeds.value.some(item => item.id === drug.id)) {
      return 'duplicate'
    }

    currentMeds.value.push(drug)

    return 'added'
  }

  // 현재 복용약 삭제
  function removeCurrent(id) {
    currentMeds.value = currentMeds.value.filter(
      item => item.id !== id,
    )
  }

  // 비교할 약 선택
  function setCandidate(drug) {
    candidate.value = drug
  }

  // 비교할 약 삭제
  function clearCandidate() {
    candidate.value = null
  }

  // 저장한 약 조합 불러오기
  function setCurrentMeds(meds) {
    const seen = new Set()

    currentMeds.value = meds.filter(drug => {
      if (seen.has(drug.id)) return false

      seen.add(drug.id)

      return true
    })
  }

  // 로그아웃, 회원 탈퇴, 계정 변경 시 복약정보 및 증상 초기화
  function reset() {
    sessionVersion.value++
    currentMeds.value = []
    candidate.value = null
    symptom.value = ''
  }

  return {
    currentMeds,
    candidate,
    symptom,
    SYMPTOM_MAX,
    sessionVersion,
    canCheck,
    addCurrent,
    removeCurrent,
    setCandidate,
    clearCandidate,
    setCurrentMeds,
    reset,
  }
})