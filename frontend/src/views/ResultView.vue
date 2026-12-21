<script setup>
import { ref, watch } from 'vue'
import { checkCombination } from '@/api/drugApi'
import NoticeBox from '@/components/common/NoticeBox.vue'
import ResultSummary from '@/components/result/ResultSummary.vue'
import PairCard from '@/components/result/PairCard.vue'
import AiExplainCard from '@/components/result/AiExplainCard.vue'
import SaveForm from '@/components/result/SaveForm.vue'
import { useSavedStore } from '@/stores/useSavedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useMedStore } from '@/stores/useMedStore'
const med = useMedStore()
const result = ref(null)
const loading = ref(false)
const failed = ref(false)
const retry = ref(0)

// 약 조합을 검사해서 나온 값을 저장. 
// result에는 highestLevel과 pairs[medicine, level, message]가 저장.


watch(
  [() => [...med.currentMeds], () => med.candidate, retry],
  async ([currentMeds, candidate], _previous, onCleanup) => {
    let active = true
    onCleanup(() => { active = false })
    result.value = null
    failed.value = false
    loading.value = false
    if (!currentMeds.length || !candidate) return
    loading.value = true
    try {
      const response = await checkCombination(currentMeds, candidate)
      if (active) result.value = response
    } catch (error) {
      console.error('병용 판정 실패:', error)
      if (active) failed.value = true
    } finally {
      if (active) loading.value = false
    }
  },
  { immediate: true },
)

// 복용약 저장
const saved = useSavedStore()
const toast = useToastStore()

//issue-> 중복일때 뜨는 토스트
function save(name) {
  const status = saved.addRecord(med.currentMeds, name)

  //중복일때
  if(status === 'duplicate') {
    toast.show('이미 사용 중인 저장명입니다.')
  } 
  //저장성공시
  else if(status === 'added') {
     toast.show(saved.memoryOnly ? '현재 조합을 임시 저장했어요.' : '현재 조합을 저장했어요.')
  }

  // if (!med.currentMeds.length) return
  // saved.addRecord(med.currentMeds, name)
  // toast.show(saved.memoryOnly ? '현재 조합을 임시 저장했어요.' : '현재 조합을 저장했어요.')
}
</script>


<template>
  <section class="result-view" aria-labelledby="results-title">
    <RouterLink class="button ghost" :to="{ name: 'register' }">← 다시 등록하기</RouterLink>
    <h1 id="results-title" class="page-title" tabindex="-1">병용 확인 결과</h1>
    <!-- 조회가 끝나면 요약과 복용약별 카드를 응답 순서대로 표시합니다. -->
    <div class="result-content" :aria-busy="loading">
      <p v-if="loading" class="empty" role="status">병용 정보를 불러오는 중이에요.</p>
      <div v-else-if="failed" class="panel">
        <p role="status">결과를 불러오지 못했어요.</p>
        <button class="button ghost retry" type="button" @click="retry++">다시 시도</button>
      </div>
      <template v-else-if="result?.pairs.length">
        <ResultSummary :candidate-name="med.candidate.name" :highest-level="result.highestLevel" />
        <PairCard
          v-for="pair in result.pairs"
          :key="pair.medicine.id"
          :pair="pair"
          :candidate-name="med.candidate.name"
        />
        <AiExplainCard :current-meds="med.currentMeds" :candidate="med.candidate" />
      </template>
      <p v-else class="empty">검사 결과를 보려면 복용 중인 약과 새로 먹으려는 약을 선택해 주세요.</p>
    </div>
    <SaveForm v-if="med.currentMeds.length" @save="save" />
    <NoticeBox title="이 결과는 참고용이에요">
      식약처 DUR 정보를 바탕으로 한 안내예요. 제형·용량·복용 방법은 구분하지 않아요.
      실제 복약 판단에 사용하지 말고, 복용 전 의사·약사와 상담해 주세요.
    </NoticeBox>
  </section>
</template>



<style scoped>
.result-view {
  max-width: 720px;
  margin-inline: auto;
}
.result-content {
  display: grid;
  gap: 12px;
  margin-top: 24px;
}
.retry {
  margin-top: 12px;
}
</style>
