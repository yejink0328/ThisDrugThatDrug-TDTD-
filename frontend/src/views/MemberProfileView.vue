<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/useAuthStore'
import { useToastStore } from '@/stores/useToastStore'
import AppIcon from '@/components/common/AppIcon.vue'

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
    const status = await auth.withdraw()
    confirmDialog.value?.close()
    await router.replace({ name: 'register' })
    toast.show(status === 202
      ? '탈퇴가 접수됐어요. 처리가 끝날 때까지 계정 이용이 제한돼요.'
      : '회원 탈퇴가 완료됐어요.')
  } catch (error) {
    confirmDialog.value?.close()
    if (!error.response || error.response.status === 500) {
      void auth.signOut().catch(() => {})
      await router.replace({ name: 'register' })
      toast.show('탈퇴 접수 여부를 확인할 수 없어 로그아웃했어요. 관리자에게 문의해 주세요.')
      return
    }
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
  <section
    class="profile-page"
    aria-labelledby="profile-title"
  >
    <RouterLink
      class="back-link"
      :to="{ name: 'register' }"
    >
      <AppIcon
        name="arrow-left"
        :size="18"
        aria-hidden="true"
      />

      처음 화면
    </RouterLink>

    <h1
      id="profile-title"
      class="page-title"
      tabindex="-1"
    >
      회원 정보 수정
    </h1>

    <!-- 이름 변경 -->
    <form
      class="panel profile-panel"
      @submit.prevent="saveName"
    >
      <div class="profile-heading">
        <span class="profile-icon" aria-hidden="true">
          <AppIcon name="user" :size="25" />
        </span>

        <h2>회원 이름</h2>
      </div>

      <p id="name-hint" class="profile-description">
        이약저약 화면에 표시되는 이름이에요.
        카카오 계정 이름은 바뀌지 않아요.
      </p>

      <div class="name-field">
        <label for="member-name">
          이름
        </label>

        <input
          id="member-name"
          v-model="name"
          type="text"
          maxlength="30"
          placeholder="이름을 입력해 주세요."
          aria-describedby="name-hint name-count"
          :disabled="saving || withdrawing"
        />

        <span id="name-count" class="name-count">
          {{ name.length }} / 30
        </span>
      </div>

      <div class="profile-actions">
        <button
          class="button"
          type="submit"
          :disabled="saving || withdrawing"
        >
          <AppIcon
            name="check"
            :size="18"
            aria-hidden="true"
          />

          {{ saving ? '저장 중…' : '이름 저장' }}
        </button>
      </div>
    </form>

    <!-- 오류 안내 -->
    <div
      v-if="errorMessage"
      class="profile-error"
      role="alert"
    >
      <AppIcon
        name="warning"
        :size="20"
        aria-hidden="true"
      />

      <p>{{ errorMessage }}</p>
    </div>

    <!-- 회원 탈퇴 -->
    <section
      class="panel withdraw-panel"
      aria-labelledby="withdraw-heading"
    >
      <div>
        <h2 id="withdraw-heading">
          회원 탈퇴
        </h2>

        <p>
          탈퇴하면 서비스 계정을 복구할 수 없어요.
        </p>
      </div>

      <button
        class="button danger-button"
        type="button"
        :disabled="saving || withdrawing"
        @click="openConfirmation"
      >
        회원 탈퇴
      </button>
    </section>

    <!-- 탈퇴 확인 모달 -->
    <dialog
      ref="confirmDialog"
      class="withdraw-dialog"
      aria-labelledby="withdraw-title"
      aria-describedby="withdraw-description"
      @cancel.prevent="closeConfirmation"
    >
      <span class="warning-icon" aria-hidden="true">
        <AppIcon name="warning" :size="30" />
      </span>

      <h2 id="withdraw-title">
        정말 탈퇴하시겠어요?
      </h2>

      <p id="withdraw-description">
        카카오 연결이 해제되고 서비스 계정과
        계정에 저장된 조합이 삭제돼요.
        이 작업은 되돌릴 수 없어요.
      </p>

      <label class="confirm-check">
        <input
          v-model="confirmed"
          type="checkbox"
          :disabled="withdrawing"
        />

        삭제 내용을 확인했어요.
      </label>

      <div class="confirm-actions">
        <button
          class="button"
          type="button"
          :disabled="withdrawing"
          autofocus
          @click="closeConfirmation"
        >
          취소
        </button>

        <button
          class="button danger-button"
          type="button"
          :disabled="!confirmed || withdrawing"
          @click="withdraw"
        >
          {{ withdrawing ? '탈퇴 중…' : '탈퇴하기' }}
        </button>
      </div>
    </dialog>
  </section>
</template>

<style scoped>
.profile-page {
  width: 100%;
  max-width: 680px;

  margin-inline: auto;
}

.back-link {
  display: inline-flex;
  align-items: center;

  min-height: 44px;

  gap: 8px;

  color: var(--secondary);

  font-size: 15px;

  text-decoration: none;
}

.back-link:hover {
  color: var(--p700);
}

.page-title {
  margin: 12px 0 24px;

  font-size: var(--font-4xl);
  font-weight: var(--weight-bold);
}

/* 회원 정보 카드 */

.profile-panel {
  padding: 30px;

  border-radius: var(--radius-card);
}

.profile-heading {
  display: flex;
  align-items: center;

  gap: 12px;
}

.profile-icon,
.warning-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 46px;
  height: 46px;

  border-radius: 15px;

  background: var(--p50);
  color: var(--p700);
}

.profile-heading h2,
.withdraw-panel h2 {
  margin: 0;

  color: var(--ink);

  font-size: 20px;
  font-weight: var(--weight-bold);
}

.profile-description,
.withdraw-panel p {
  margin: 12px 0 0;

  color: var(--secondary);

  font-size: 15px;
  line-height: 1.7;

  word-break: keep-all;
}

/* 이름 입력 */

.name-field {
  display: flex;
  flex-direction: column;

  gap: 8px;

  margin-top: 24px;
}

.name-field label {
  color: var(--ink);

  font-size: 16px;
  font-weight: var(--weight-medium);
}

.name-field input[type='text'] {
  width: 100%;

  border-radius: 14px;
}

.name-count {
  align-self: flex-end;

  color: var(--secondary);

  font-size: 13px;
}

.profile-actions {
  display: flex;
  justify-content: flex-end;

  margin-top: 18px;
}

.profile-actions .button {
  min-width: 136px;
}

/* 에러 메시지 */

.profile-error {
  display: flex;
  align-items: flex-start;

  gap: 10px;

  margin-top: 16px;
  padding: 16px;

  border-radius: 14px;

  background: var(--danger-light);
  color: var(--danger-text);

  font-size: 14px;
  line-height: 1.6;
}

.profile-error p {
  margin: 0;
}

/* 회원 탈퇴 */

.withdraw-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;

  gap: 18px;

  margin-top: 22px;
  padding: 28px;
}

.danger-button:not(:disabled) {
  background: var(--danger-light);
  color: var(--danger-text);
}

.danger-button:not(:disabled):hover,
.danger-button:not(:disabled):focus-visible {
  background: var(--danger-text);
  color: var(--white);
}

/* 탈퇴 확인 모달 */

.withdraw-dialog {
  position: fixed;
  inset: 0;

  width: min(440px, calc(100% - 32px));
  max-height: 90dvh;

  margin: auto;
  padding: 32px;

  overflow-y: auto;

  border: none;
  border-radius: 24px;

  background: var(--white);
  color: var(--ink);

  box-shadow: var(--shadow-modal);
}

.withdraw-dialog::backdrop {
  background: rgb(23 31 58 / 40%);

  backdrop-filter: blur(3px);
}

.warning-icon {
  width: 54px;
  height: 54px;

  background: var(--danger-light);
  color: var(--danger-text);
}

.withdraw-dialog h2 {
  margin: 20px 0 12px;

  font-size: 23px;
  font-weight: var(--weight-bold);
}

.withdraw-dialog p {
  margin: 0;

  color: var(--secondary);

  font-size: 15px;
  line-height: 1.8;

  word-break: keep-all;
}

.confirm-check {
  display: flex;
  align-items: center;

  min-height: 44px;

  gap: 10px;

  margin-top: 18px;

  font-size: 15px;

  cursor: pointer;
}

.confirm-check input {
  flex-shrink: 0;

  width: 19px;
  height: 19px;

  margin: 0;

  accent-color: var(--danger-text);
}

.confirm-actions {
  display: flex;

  gap: 10px;

  margin-top: 24px;
}

.confirm-actions .button {
  flex: 1;
}

/* 모바일 */

@media (max-width: 767px) {
  .page-title {
    font-size: 25px;
  }

  .profile-panel,
  .withdraw-panel {
    padding: 20px;
  }

  .profile-heading h2,
  .withdraw-panel h2 {
    font-size: 18px;
  }

  .profile-description,
  .withdraw-panel p {
    font-size: 14px;
  }

  .profile-actions .button {
    width: 100%;
  }

  .withdraw-panel {
    align-items: flex-start;
    flex-direction: column;
  }

  .withdraw-dialog {
    padding: 24px;
  }

  .withdraw-dialog h2 {
    font-size: 21px;
  }

  .withdraw-dialog p {
    font-size: 14px;
  }
}
</style>