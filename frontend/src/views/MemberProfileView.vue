<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/useAuthStore'
import { useToastStore } from '@/stores/useToastStore'

const router = useRouter()
const auth = useAuthStore()
const toast = useToastStore()
const name = ref('')
const errorMessage = ref('')
const saving = ref(false)
const withdrawing = ref(false)
const confirmed = ref(false)
const confirmDialog = ref(null)

watch(() => auth.member?.displayName, (value) => {
  name.value = value ?? ''
}, { immediate: true })

async function handleExpired(error) {
  if (error.response?.status !== 401) return false
  auth.member = null
  toast.show('로그인이 만료됐어요. 다시 로그인해 주세요.')
  await router.replace({ name: 'register' })
  return true
}

async function saveName() {
  if (saving.value || withdrawing.value) return
  errorMessage.value = ''
  const nextName = name.value.trim()
  if (!nextName || nextName.length > 30) {
    errorMessage.value = '이름을 1~30자로 입력해 주세요.'
    return
  }
  saving.value = true
  try {
    const member = await auth.saveDisplayName(nextName)
    name.value = member.displayName
    toast.show('회원 이름을 수정했어요.')
  } catch (error) {
    if (!(await handleExpired(error))) {
      errorMessage.value = error.response?.status === 400
        ? '이름을 1~30자로 입력해 주세요.'
        : '이름을 저장하지 못했어요. 다시 시도해 주세요.'
    }
  } finally {
    saving.value = false
  }
}

function openConfirmation() {
  confirmed.value = false
  errorMessage.value = ''
  confirmDialog.value?.showModal()
}

function closeConfirmation() {
  if (!withdrawing.value) confirmDialog.value?.close()
}

async function withdraw() {
  if (!confirmed.value || withdrawing.value || saving.value) return
  withdrawing.value = true
  errorMessage.value = ''
  try {
    await auth.withdraw()
    confirmDialog.value?.close()
    await router.replace({ name: 'register' })
    toast.show('회원 탈퇴가 완료됐어요.')
  } catch (error) {
    confirmDialog.value?.close()
    if (!(await handleExpired(error))) {
      errorMessage.value = error.response?.status === 503
        ? '지금은 회원 탈퇴를 사용할 수 없어요. 관리자에게 문의해 주세요.'
        : '탈퇴를 완료하지 못했어요. 다시 시도해 주세요.'
    }
  } finally {
    withdrawing.value = false
  }
}
</script>

<template>
  <section class="profile-page" aria-labelledby="profile-title">
    <h1 id="profile-title" class="page-title" tabindex="-1">회원 정보 수정</h1>
    <form class="panel profile-panel" @submit.prevent="saveName">
      <label for="member-name">회원 이름</label>
      <p id="name-hint" class="caption">이약저약 화면에 표시되는 이름이에요. 카카오 계정 이름은 바뀌지 않아요.</p>
      <input id="member-name" v-model="name" maxlength="30" aria-describedby="name-hint" />
      <button class="button" type="submit" :disabled="saving || withdrawing">
        {{ saving ? '저장 중…' : '이름 저장' }}
      </button>
    </form>

    <section class="panel profile-panel" aria-labelledby="withdraw-heading">
      <h2 id="withdraw-heading">회원 탈퇴</h2>
      <button class="button ghost danger-button" type="button" :disabled="saving || withdrawing" @click="openConfirmation">
        회원 탈퇴
      </button>
    </section>
    <p v-if="errorMessage" role="alert">{{ errorMessage }}</p>

    <dialog ref="confirmDialog" aria-labelledby="withdraw-title" @cancel.prevent="closeConfirmation">
      <h2 id="withdraw-title">정말 탈퇴하시겠어요?</h2>
      <p>카카오 연결이 해제되고 서비스 계정과 계정에 저장된 조합이 삭제돼요. 이 작업은 되돌릴 수 없어요.</p>
      <label>
        <input v-model="confirmed" type="checkbox" :disabled="withdrawing" />
        삭제 내용을 확인했어요.
      </label>
      <div class="confirm-actions">
        <button class="button ghost" type="button" :disabled="withdrawing" autofocus @click="closeConfirmation">취소</button>
        <button class="button ghost danger-button" type="button" :disabled="!confirmed || withdrawing" @click="withdraw">
          {{ withdrawing ? '탈퇴 중…' : '탈퇴하기' }}
        </button>
      </div>
    </dialog>
  </section>
</template>

<style scoped>
.profile-page {
  max-width: 640px;
  margin-inline: auto;
}
.profile-panel {
  display: grid;
  justify-items: start;
  gap: 12px;
  padding: 20px;
  margin-block: 16px;
}
.profile-panel input {
  width: 100%;
  padding: 8px;
}
.danger-button {
  color: #a51d32;
}
dialog {
  width: min(420px, calc(100% - 32px));
  padding: 24px;
}
dialog::backdrop {
  background: rgba(32, 32, 39, .45);
}
.confirm-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}
</style>
