import { computed, ref } from 'vue'

export const maxLength = 100
export const prompts = [
  { id: 'explain', label: '결과를 쉽게 설명해 주세요' },
  { id: 'why', label: '왜 이런 결과가 나왔나요?' },
  { id: 'careful', label: '같이 먹을 때 무엇을 조심해야 하나요?' },
  { id: 'timing', label: '시간 간격을 두고 먹으면 되나요?' },
  { id: 'ask', label: '병원이나 약국에서 뭐라고 물어보면 되나요?' },
]

// 대화는 현재 결과 컴포넌트 안에서만 유지하고 서버에는 매번 질문 하나만 보낸다.
export function useResultChat(props, { explainCombination, askQuestion }) {
  const turns = ref([])
  const draft = ref('')
  const busy = ref(false)
  const remaining = ref(null)
  const limit = ref(null)
  const exhausted = computed(() => remaining.value === 0)
  const canSend = computed(() => !busy.value && !exhausted.value &&
    draft.value.trim().length > 0 && draft.value.length <= maxLength)

  async function send(prompt) {
    const explain = prompt?.id === 'explain'
    if (busy.value || (!explain && exhausted.value) || (!prompt && !canSend.value)) return
    const label = prompt?.label ?? draft.value.trim()
    const id = prompt?.id
    if (!prompt) draft.value = ''
    busy.value = true
    turns.value.push({ id, label, answer: '', error: '', retry: false })
    const turn = turns.value.at(-1)
    const { currentMeds, candidate, symptom } = props
    try {
      if (explain) {
        turn.answer = await explainCombination(currentMeds, candidate, symptom)
      } else {
        const payload = id ? { questionId: id } : { question: label }
        const result = await askQuestion(currentMeds, candidate, payload, symptom)
        turn.answer = result.answer
        remaining.value = result.remaining
        limit.value = result.limit
      }
      if (!turn.answer?.trim()) throw new Error('Empty AI response')
    } catch (error) {
      const status = error.response?.status
      if (!explain && status === 429) {
        remaining.value = 0
        turn.error = '오늘 이 조합에 대한 질문 횟수를 모두 사용했어요.'
      } else if (status === 400) {
        turn.error = '질문을 확인하고 다시 입력해 주세요.'
      } else {
        turn.error = '답변을 불러오지 못했어요. 기본 조회 결과를 확인해 주세요.'
        turn.retry = true
      }
      if (!id && !draft.value) draft.value = label
    } finally {
      busy.value = false
    }
  }

  return { turns, draft, busy, remaining, limit, exhausted, canSend, send }
}
