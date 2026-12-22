<script setup>
import { useMedStore } from '@/stores/useMedStore'

// 비교할 약을 더하려는 이유(새로 생긴 증상)를 적는 칸이에요. 선택 입력이에요.
// 적은 내용은 결과 화면의 AI 설명과 질문에 함께 쓰여요.
const med = useMedStore()
</script>

<template>
  <div class="symptom-field">
    <label for="symptom-input" class="symptom-label">
      어떤 증상 때문에 이 약을 더하려고 하나요? <span class="optional">(선택)</span>
    </label>
    <textarea
      id="symptom-input"
      v-model="med.symptom"
      rows="3"
      :maxlength="med.SYMPTOM_MAX"
      placeholder="예) 허리 통증으로 처방약을 먹는 중인데 두통이 계속돼요"
      aria-describedby="symptom-help"
    ></textarea>
    <div class="symptom-meta">
      <p id="symptom-help">적어 주시면 AI가 상황에 맞춰 설명해 드려요. 이름·연락처 같은 개인정보는 적지 마세요.</p>
      <span aria-hidden="true">{{ med.symptom.length }}/{{ med.SYMPTOM_MAX }}</span>
    </div>
  </div>
</template>

<style scoped>
.symptom-field {
  margin-top: 20px;
}
.symptom-label {
  display: block;
  font-weight: 700;
  color: var(--ink);
}
.optional {
  font-weight: 400;
  color: var(--muted);
}
textarea {
  display: block;
  width: 100%;
  margin-top: 8px;
  padding: 12px 14px;
  border: 1px solid var(--border-input);
  border-radius: 12px;
  background: var(--surface-light);
  color: var(--ink);
  font: inherit;
  line-height: 1.6;
  resize: vertical;
}
textarea:focus-visible {
  outline: 3px solid var(--p300);
  outline-offset: 1px;
}
.symptom-meta {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-top: 6px;
  color: var(--muted);
  font-size: 14px;
}
</style>
