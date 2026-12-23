<script setup>
import { nextTick, ref, watch } from 'vue'
import { askQuestion, explainCombination } from '@/api/drugApi'
import AppIcon from '@/components/common/AppIcon.vue'
import { maxLength, prompts, useResultChat } from './useResultChat'

const props = defineProps({
  currentMeds: { type: Array, required: true },
  candidate: { type: Object, required: true },
  symptom: { type: String, default: '' },
})
const { turns, draft, busy, remaining, limit, exhausted, canSend, send } =
  useResultChat(props, { askQuestion, explainCombination })
const log = ref(null)
const showPrompts = ref(true)

async function scrollToEnd() {
  await nextTick()
  if (log.value) log.value.scrollTop = log.value.scrollHeight
}

watch(busy, pending => {
  if (pending) showPrompts.value = false
  scrollToEnd()
})
watch(showPrompts, scrollToEnd)
</script>

<template>
  <aside id="result-chat" tabindex="-1" aria-labelledby="chat-title" class="chat">
    <header>
      <span class="avatar" aria-hidden="true">AI</span>
      <div>
        <h2 id="chat-title">AI 결과 도우미</h2>
        <p :title="candidate.name">{{ candidate.name }} · 먹고 있는 약 {{ currentMeds.length }}개</p>
      </div>
    </header>

    <div ref="log" class="conversation" tabindex="0" aria-label="대화 내용">
      <div role="log" aria-live="polite">
        <p class="speaker">이약저약 AI</p>
        <p class="bubble">조회 결과를 쉽게 풀어드릴게요. 약 조합에 대해 궁금한 점을 물어보세요.</p>
        <div v-for="(turn, index) in turns" :key="index" class="turn">
          <p class="bubble mine"><span class="sr-only">내 질문 </span>{{ turn.label }}</p>
          <p class="speaker">이약저약 AI</p>
          <p v-if="turn.error" class="bubble error">{{ turn.error }}</p>
          <p v-else-if="turn.answer" class="bubble">{{ turn.answer }}</p>
          <p v-else class="bubble waiting"><span class="sr-only">답변 작성 중</span><i/><i/><i/></p>
          <button v-if="turn.retry && turn.id && index === turns.length - 1"
            type="button" class="retry" @click="send(turn)">다시 시도</button>
        </div>
      </div>
      <div v-if="showPrompts" id="prompts" class="prompts">
        <button v-for="item in prompts" :key="item.id" type="button"
          :disabled="busy || (exhausted && item.id !== 'explain')" @click="send(item)">
          {{ item.label }} <AppIcon name="arrow-right" :size="16" />
        </button>
      </div>
    </div>

    <footer>
      <div class="tools">
        <button type="button" :aria-expanded="showPrompts" @click="showPrompts = !showPrompts">
          추천 질문 <AppIcon :name="showPrompts ? 'chevron-down' : 'chevron-up'" :size="15" />
        </button>
        <span v-if="remaining != null" role="status">오늘 이 조합 {{ remaining }}{{ limit ? ' / ' + limit : '' }}회 남음</span>
      </div>
      <form @submit.prevent="send()">
        <input v-model="draft" aria-label="AI에게 질문하기" :maxlength="maxLength"
          :disabled="exhausted" autocomplete="off"
          :placeholder="exhausted ? '오늘 질문 횟수를 모두 사용했어요' : '궁금한 점을 입력하세요'" />
        <small v-if="!exhausted">{{ draft.length }}/{{ maxLength }}</small>
        <button type="submit" aria-label="질문 보내기" :disabled="!canSend">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor"
            stroke-width="1.8" stroke-linejoin="round" aria-hidden="true">
            <path d="m3 10 18-7-7 18-3-8-8-3Zm8 3L21 3"/>
          </svg>
        </button>
      </form>
      <p>AI 답변은 틀릴 수 있어요. 복용 전 의사·약사와 상담해 주세요.</p>
    </footer>
  </aside>
</template>

<style scoped>
.chat button {
  display: inline-flex; align-items: center; justify-content: center; gap: 7px;
  border: 0; background: transparent; color: inherit; font-weight: 600; cursor: pointer;
}
.chat {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: clamp(440px, 76dvh, 640px);
  border: 1px solid var(--border);
  border-radius: 24px;
  color: var(--ink);
  background: white;
  overflow: hidden;
  scroll-margin-top: calc(var(--header-height) + 12px);
  box-shadow: 0 8px 28px #1823420a;
}
@media (min-width: 960px) {
  .chat {
    position: fixed;
    top: calc(var(--header-height) + 20px);
    right: max(var(--page-padding), calc((100% - var(--result-width)) / 2 + var(--page-padding)));
    width: var(--chat-width);
    height: calc(100dvh - var(--header-height) - 40px);
    z-index: 5;
  }
}
.chat p, .chat h2 { margin: 0; }
header, .tools, form { display: flex; align-items: center; gap: 10px; }
header { background: var(--surface-light); padding: 18px 20px; border-bottom: 1px solid var(--border-soft); }
header div { flex: 1; min-width: 0; }
h2 { font-size: 18px; line-height: 1.4; }
header p { text-overflow: ellipsis; white-space: nowrap; overflow: hidden; }
header p, .tools, footer p { font-size: 13px; color: var(--secondary); }
.avatar {
  display: grid; place-items: center; width: 40px; height: 40px; border-radius: 50%;
  background: var(--mint-light); color: var(--mint-text); font-weight: 800;
}
.conversation { flex: 1; min-height: 0; overflow-y: auto; overscroll-behavior: contain; padding: 20px; }
.speaker { font-size: 13px; font-weight: 700; color: var(--body); }
.speaker::before {
  content: ''; display: inline-block; width: 9px; height: 9px; border-radius: 50%;
  margin-right: 6px; background: var(--mint);
}
.chat .bubble {
  margin-top: 7px; padding: 12px 16px; width: fit-content; max-width: 91%;
  background: #4547d9; color: white; border-radius: 4px 18px 18px;
  line-height: 1.65; font-size: 15px; white-space: pre-wrap; overflow-wrap: anywhere;
}
.chat .mine {
  margin: 18px 0 18px auto; background: white; color: var(--ink);
  border: 1px solid var(--border-input); border-radius: 18px 4px 18px 18px;
}
.chat .error { background: #fff2e3; color: #804300; }
.prompts { margin-top: 18px; display: grid; gap: 7px; }
.chat .prompts button {
  justify-content: space-between; padding: 11px 13px; text-align: left;
  border: 1px solid var(--border); font-size: 14px; border-radius: 14px; color: var(--body);
}
.chat .prompts button:first-child, .chat .prompts button:enabled:hover {
  background: var(--p50); color: var(--p600); border-color: var(--p200);
}
.chat .retry, .tools button { color: var(--p600); padding: 8px 0; }
.chat button:disabled { opacity: .5; cursor: default; }
footer { padding: 6px 18px 16px; border-top: 1px solid var(--border-soft); }
.tools { justify-content: space-between; flex-wrap: wrap; gap: 0; }
form { border: 1px solid var(--border-input); padding: 7px 7px 7px 13px; border-radius: 16px; }
form:focus-within { border-color: var(--p500); }
input { flex: 1; min-width: 0; border: none; font-size: 16px; color: var(--ink); background: transparent; }
input:focus { outline: none; }
small { color: var(--secondary); font-size: 12px; }
.chat form button { border-radius: 12px; width: 38px; height: 38px; background: var(--p600); color: white; }
.chat footer p { margin-top: 10px; font-size: 12px; text-align: center; line-height: 1.5; }
.waiting i { display: inline-block; width: 6px; height: 6px; border-radius: 50%; background: white; margin: 3px; }
@media (prefers-reduced-motion: no-preference) {
  .waiting i { animation: pulse 1s infinite alternate; }
  .waiting i:nth-of-type(2) { animation-delay: .2s; }
  .waiting i:last-child { animation-delay: .4s; }
  @keyframes pulse { to { opacity: .25; } }
}
@media (max-width: 520px) {
  header, .conversation { padding: 14px 16px; }
  footer { padding: 5px 14px calc(12px + env(safe-area-inset-bottom)); }
}
</style>
