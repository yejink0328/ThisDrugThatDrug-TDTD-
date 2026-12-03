<script setup>
import { nextTick, ref } from 'vue'

// 입력과 포커스는 폼에서 관리하고, 저장할 이름을 이벤트로 부모에게 전달합니다.
const emit = defineEmits(['save'])
const name = ref('')
const showName = ref(false)
const nameInput = ref(null)
const submitButton = ref(null)
// 입력란이 DOM에 표시된 다음에 포커스를 옮깁니다.
async function toggleName() {
  showName.value = !showName.value
  if (showName.value) {
    await nextTick()
    nameInput.value?.focus()
  } else {
    name.value = ''
  }
}
function submit() {
  emit('save', name.value)
  name.value = ''
  showName.value = false
  submitButton.value?.focus()
}
</script>

<template>
  <form class="panel save-panel" aria-labelledby="save-title" @submit.prevent="submit">
    <h2 id="save-title">현재 복용약 저장</h2>
    <p class="caption">저장하면 다음에 복용 중인 약을 바로 불러올 수 있어요.</p>

    <div id="saved-name-option" v-show="showName" class="name-option">
      <label for="saved-name">저장 이름 (선택)</label>
      <input
        id="saved-name"
        ref="nameInput"
        v-model="name"
        type="text"
        maxlength="20"
        placeholder="예: 아침 복용약"
        :disabled="!showName"
      />
    </div>

    <div class="save-controls">
      <button ref="submitButton" class="button" type="submit">저장하기</button>
      <button
        class="button ghost"
        type="button"
        :aria-expanded="showName"
        aria-controls="saved-name-option"
        @click="toggleName"
      >
        {{ showName ? '저장 이름 사용 안 함' : '저장 이름 추가 (선택)' }}
      </button>
      <RouterLink class="button ghost" :to="{ name: 'history' }">저장 내역 보기</RouterLink>
    </div>
  </form>
</template>

<style scoped>
.save-panel {
  margin-top: 32px;
}
.name-option {
  max-width: 440px;
  margin-top: 16px;
}
.name-option label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
}
.name-option input {
  width: 100%;
  min-height: 52px;
  padding: 12px 16px;
  border: 1px solid var(--border);
  background: var(--white);
  color: var(--ink);
}
.save-controls {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}
@media (max-width: 560px) {
  .save-controls {
    flex-direction: column;
  }
}
</style>
