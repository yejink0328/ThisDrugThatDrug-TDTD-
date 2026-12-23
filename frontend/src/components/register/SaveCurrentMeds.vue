<script setup>
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useMedStore } from '@/stores/useMedStore'
import { useSavedStore } from '@/stores/useSavedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useAuthStore } from '@/stores/useAuthStore'

// 먹고 있는 약을 '내 약 목록'에 저장합니다. (결과 화면에서 약 선택 화면으로 옮김)
// 더 먹으려는 약은 저장하지 않아요.
const med = useMedStore()
const saved = useSavedStore()
const toast = useToastStore()
const auth = useAuthStore()
const name = ref('')
const saving = ref(false)

const MESSAGES = {
  added: '내 약 목록에 저장했어요.',
  alreadySaved: '이미 내 약 목록에 있는 약 구성이에요.',
  duplicateName: '이미 쓰고 있는 이름이에요. 다른 이름을 입력해 주세요.',
  duplicateComposition: '같은 약으로 구성된 목록이 이미 있어요.',
  duplicate: '같은 이름이나 같은 약 구성이 이미 있어요.',
  unauthorized: '로그인이 만료됐어요. 다시 로그인해 주세요.',
  empty: '저장할 약을 먼저 추가해 주세요.',
}

async function save() {
  if (!auth.isLoggedIn) {
    toast.show('로그인 후 저장할 수 있어요.')
    return
  }
  if (saving.value || !med.currentMeds.length) return
  saving.value = true
  try {
    const status = await saved.addRecord(med.currentMeds, name.value)
    if (status === 'cancelled') return
    toast.show(MESSAGES[status] ?? '저장 결과를 확인하지 못했어요.')
    if (status === 'added') name.value = ''
  } catch {
    toast.show('저장하지 못했어요. 다시 시도해 주세요.')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div v-if="med.currentMeds.length" class="save-current">
    <form v-if="auth.isLoggedIn" @submit.prevent="save">
      <label for="save-current-name">
        내 약 목록에 저장 <span class="optional">(이름은 선택)</span>
      </label>
      <div class="save-row">
        <input
          id="save-current-name"
          v-model="name"
          type="text"
          maxlength="20"
          autocomplete="off"
          placeholder="예: 아침에 먹는 약"
          :readonly="saving"
        />
        <button class="button" type="submit" :disabled="saving">
          {{ saving ? '저장 중…' : '저장' }}
        </button>
      </div>
      <p class="help">다음에 상단의 '내 약 목록'에서 바로 불러올 수 있어요.</p>
    </form>
    <p v-else class="help">
      로그인하면 먹고 있는 약을 내 약 목록에 저장해 두고 다음에 불러올 수 있어요.
      <RouterLink :to="{ name: 'login' }">로그인하기</RouterLink>
    </p>
  </div>
</template>

<style scoped>
.save-current {
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}
label {
  display: block;
  font-weight: 700;
  color: var(--ink);
}
.optional {
  font-weight: 400;
  color: var(--muted);
}
.save-row {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}
input {
  flex: 1;
  min-width: 0;
  min-height: 44px;
  padding: 0 12px;
  border: 1px solid var(--border-input);
  border-radius: 12px;
  background: var(--surface-light);
  color: var(--ink);
  font: inherit;
}
input:focus-visible {
  outline: 3px solid var(--p300);
  outline-offset: 1px;
}
.help {
  margin-top: 6px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.6;
}
.help a {
  font-weight: 700;
  color: var(--p600);
}
</style>
