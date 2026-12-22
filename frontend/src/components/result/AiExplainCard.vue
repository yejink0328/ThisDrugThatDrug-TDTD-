<script setup>
import { computed, ref, watch } from 'vue'
import { explainCombination } from '@/api/drugApi'

// 위 판정 결과를 AI가 쉬운 말로 풀어 줍니다. 버튼을 눌렀을 때만 AI를 부릅니다.
// 새 판정을 만드는 것이 아니라, 서버가 판정한 결과를 설명하는 것입니다.
const props = defineProps({
  currentMeds: { type: Array, required: true },
  candidate: { type: Object, required: true },
  symptom: { type: String, default: '' }, // 등록 화면에서 적은 증상(선택)
})

const status = ref('idle') // 'idle' | 'loading' | 'done' | 'failed'
const text = ref('')

// 약 조합이 바뀌면 이전 설명을 지웁니다.
const signature = computed(
  () => `${props.candidate.id}|${props.currentMeds.map(drug => drug.id).join(',')}|${props.symptom.trim()}`,
)
watch(signature, () => {
  status.value = 'idle'
  text.value = ''
})

async function ask() {
  if (status.value === 'loading') return
  const requested = signature.value
  status.value = 'loading'
  try {
    const explanation = await explainCombination(props.currentMeds, props.candidate, props.symptom)
    if (requested !== signature.value) return // 기다리는 사이에 조합이 바뀌었어요
    text.value = explanation
    status.value = 'done'
  } catch (error) {
    console.error('AI 설명 실패:', error)
    if (requested === signature.value) status.value = 'failed'
  }
}
</script>

<template>
  <section class="panel ai-card" aria-labelledby="ai-title">
    <h2 id="ai-title">쉬운 말로 설명 보기</h2>
    <p class="caption">위 결과를 AI가 쉬운 말로 풀어 써요. 새로운 판정이 아니라 위 결과를 설명하는 거예요.</p>

    <div v-if="status === 'idle'" class="ai-body">
      <button class="button" type="button" @click="ask">AI 설명 보기</button>
    </div>

    <p v-else-if="status === 'loading'" class="ai-body" role="status">
      설명을 만드는 중이에요. 잠시만 기다려 주세요.
    </p>

    <div v-else-if="status === 'failed'" class="ai-body" role="status">
      <p>지금은 AI 설명을 만들 수 없어요. 위의 기본 안내를 확인해 주세요.</p>
      <button class="button ghost retry" type="button" @click="ask">다시 시도</button>
    </div>

    <div v-else class="ai-body" role="status">
      <p class="ai-text">{{ text }}</p>
      <p class="caption">AI가 만든 설명이라 틀릴 수 있어요. 복용 판단은 의사·약사와 상담해 주세요.</p>
    </div>
  </section>
</template>

<style scoped>
.ai-card {
  border-left: 4px solid var(--p300);
}
.ai-body {
  margin-top: 16px;
}
.ai-text {
  white-space: pre-line;
  line-height: 1.7;
}
.retry {
  margin-top: 12px;
}
</style>
