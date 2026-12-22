<script setup>
import { computed, ref, watch } from 'vue'
import { askQuestion } from '@/api/drugApi'

// 위 판정 결과에 대해 AI에게 물어봐요. 예상 질문을 누르거나 직접 입력할 수 있어요.
// 예상 질문 id는 서버(AiChatService)가 정한 것과 같아야 해요.
const props = defineProps({
  currentMeds: { type: Array, required: true },
  candidate: { type: Object, required: true },
  symptom: { type: String, default: '' }, // 등록 화면에서 적은 증상(선택)
})

const MAX_LENGTH = 100
const QUESTIONS = [
  { id: 'why', text: '왜 이런 결과가 나왔나요?' },
  { id: 'careful', text: '같이 먹을 때 무엇을 조심해야 하나요?' },
  { id: 'timing', text: '시간 간격을 두고 먹으면 되나요?' },
  { id: 'ask', text: '병원이나 약국에서 뭐라고 물어보면 되나요?' },
]

const draft = ref('')
const thread = ref([]) // [{ key, question, answer }]
const loading = ref(false)
const notice = ref('')
const remaining = ref(null)
const limit = ref(null)
let seq = 0

// 약 조합이 바뀌면 이전 대화를 지웁니다.
const signature = computed(
  () => `${props.candidate.id}|${props.currentMeds.map(drug => drug.id).join(',')}|${props.symptom.trim()}`,
)
watch(signature, () => {
  draft.value = ''
  thread.value = []
  loading.value = false
  notice.value = ''
  remaining.value = null
  limit.value = null
})

const soldOut = computed(() => remaining.value === 0)
const blocked = computed(() => loading.value || soldOut.value)
const canSend = computed(() => !blocked.value && draft.value.trim().length > 0)

// 예상 질문 하나를 보내거나(questionId), 직접 쓴 질문을 보냅니다(question).
async function send({ questionId, question, label }) {
  if (blocked.value) return
  const requested = signature.value
  loading.value = true
  notice.value = ''
  try {
    const result = await askQuestion(props.currentMeds, props.candidate, { questionId, question }, props.symptom)
    if (requested !== signature.value) return // 기다리는 사이에 조합이 바뀌었어요
    thread.value.push({ key: ++seq, question: label, answer: result.answer })
    remaining.value = result.remaining
    limit.value = result.limit
    if (question) draft.value = ''
  } catch (error) {
    console.error('AI 질문 실패:', error)
    if (requested !== signature.value) return
    const status = error?.response?.status
    if (status === 429) {
      remaining.value = 0
      notice.value = error.response.data?.message ?? '오늘 물어볼 수 있는 횟수를 모두 사용했어요.'
    } else if (status === 400) {
      notice.value = error.response.data?.message ?? '질문을 확인해 주세요.'
    } else {
      notice.value = '지금은 답을 만들 수 없어요. 위의 기본 안내를 확인해 주세요.'
    }
  } finally {
    if (requested === signature.value) loading.value = false
  }
}

function sendPreset(item) {
  send({ questionId: item.id, label: item.text })
}

function sendDraft() {
  const text = draft.value.trim()
  if (!canSend.value) return
  send({ question: text, label: text })
}
</script>

<template>
  <section class="panel chat-card" aria-labelledby="chat-title">
    <h2 id="chat-title">궁금한 점 물어보기</h2>
    <p class="caption">위 결과 안의 내용으로만 답해요. 직접 입력하거나 예상 질문을 눌러 보세요.</p>

    <form class="chat-form" @submit.prevent="sendDraft">
      <label for="chat-input" class="sr-only">궁금한 점 입력</label>
      <input
        id="chat-input"
        v-model="draft"
        type="text"
        :maxlength="MAX_LENGTH"
        :disabled="blocked"
        placeholder="예) 같이 먹으면 위가 아플 수 있나요?"
        autocomplete="off"
      />
      <button class="button" type="submit" :disabled="!canSend">물어보기</button>
    </form>
    <p class="caption count" aria-hidden="true">{{ draft.length }}/{{ MAX_LENGTH }}</p>

    <p class="chips-title">예상 질문</p>
    <div class="chips">
      <button
        v-for="item in QUESTIONS"
        :key="item.id"
        class="button ghost"
        type="button"
        :disabled="blocked"
        @click="sendPreset(item)"
      >
        {{ item.text }}
      </button>
    </div>

    <p v-if="loading" class="status" role="status">답을 만드는 중이에요. 잠시만 기다려 주세요.</p>
    <p v-if="notice" class="status" role="status">{{ notice }}</p>

    <div v-for="item in thread" :key="item.key" class="turn">
      <p class="question">{{ item.question }}</p>
      <p class="answer">{{ item.answer }}</p>
    </div>

    <p v-if="remaining !== null" class="caption">
      오늘 이 약 조합에서 남은 질문: {{ remaining }}번 (하루 {{ limit }}번까지)
    </p>
    <p v-if="thread.length" class="caption">
      AI가 만든 답이라 틀릴 수 있어요. 복용 판단은 의사·약사와 상담해 주세요.
    </p>
  </section>
</template>

<style scoped>
.chat-card {
  border-left: 4px solid var(--p300);
}
.chat-form {
  display: flex;
  gap: 8px;
  margin-top: 16px;
}
.chat-form input {
  flex: 1;
  min-width: 0;
  min-height: 48px;
  padding: 0 14px;
  border: 1px solid var(--border-input);
  border-radius: 12px;
  background: var(--surface-light);
  color: var(--ink);
  font: inherit;
}
.chat-form input:focus-visible {
  outline: 3px solid var(--p300);
  outline-offset: 1px;
}
.chat-form input:disabled {
  color: var(--disabled-text);
}
.count {
  margin-top: 4px;
  text-align: right;
}
.chips-title {
  margin-top: 12px;
  font-weight: 700;
}
.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 8px;
}
.status {
  margin-top: 16px;
}
.turn {
  margin-top: 16px;
}
.question {
  font-weight: 700;
}
.answer {
  margin-top: 6px;
  white-space: pre-line;
  line-height: 1.7;
}
@media (max-width: 520px) {
  .chat-form {
    flex-direction: column;
  }
}
</style>
