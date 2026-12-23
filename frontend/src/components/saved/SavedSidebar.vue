<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import AppIcon from '@/components/common/AppIcon.vue'
import SavedHistory from '@/views/HistoryView.vue'
import { useToastStore } from '@/stores/useToastStore'
import { useAuthStore } from '@/stores/useAuthStore'

const auth = useAuthStore()

const props = defineProps({
  open: { type: Boolean, default: false },
})
const emit = defineEmits(['close'])

const router = useRouter()
const toast = useToastStore()

const dialogEl = ref(null)
const slidIn = ref(false) // 슬라이드 인 애니메이션용 클래스

watch(
  () => props.open,
  isOpen => {
    const dialog = dialogEl.value
    if (!dialog) return

    if (isOpen) {
      if (!dialog.open) dialog.showModal()
      document.body.style.overflow = 'hidden'
      toast.setHost(dialog)
      requestAnimationFrame(() => {
        if (dialog.open) slidIn.value = true
      })
    } else {
      slidIn.value = false
      toast.setHost('body')
      if (dialog.open) dialog.close()
      document.body.style.overflow = ''
    }
  },
)

// 사이드바 바깥(어두운 배경)을 눌렀을 때 닫습니다.
function onDialogClick(event) {
  if (event.target !== dialogEl.value) return

  const bounds = dialogEl.value.getBoundingClientRect()
  const outside =
    event.clientX < bounds.left ||
    event.clientX > bounds.right ||
    event.clientY < bounds.top ||
    event.clientY > bounds.bottom

  if (outside) emit('close')
}

function goTo(name) {
  emit('close')
  router.push({ name })
}

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  toast.setHost('body')
})
</script>

<template>
  <dialog
    id="sidebar"
    ref="dialogEl"
    :class="{ open: slidIn }"
    aria-labelledby="sidebar-title"
    @cancel.prevent="emit('close')"
    @click="onDialogClick"
  >
    <!-- 사이드바 제목 -->
    <div class="drawer-heading">
      <div class="drawer-title">
        <span class="drawer-icon" aria-hidden="true">
          <AppIcon name="bookmark" :size="24" />
        </span>

        <h2 id="sidebar-title">
          <RouterLink
            v-if="auth.isLoggedIn"
            :to="{ name: 'history' }"
            class="drawer-title-link"
            aria-label="내 약 목록 전체 보기"
            @click="emit('close')"
          >
            <span>내 약 목록</span>

            <AppIcon
              name="arrow-right"
              :size="20"
              aria-hidden="true"
            />
          </RouterLink>

          <span v-else>내 약 목록</span>
        </h2>
      </div>

      <button
        class="icon-button"
        type="button"
        aria-label="내 약 목록 닫기"
        autofocus
        @click="emit('close')"
      >
        <AppIcon name="close" :size="23" />
      </button>
    </div>

    <!-- 로그인 회원 -->
    <template v-if="auth.isLoggedIn">
      <div class="member-area">
        <div class="member-info">
          <span class="member-icon" aria-hidden="true">
            <AppIcon name="user" :size="23" />
          </span>

          <strong>
            {{ auth.member?.displayName || '회원' }}님
          </strong>
        </div>

        <button
          type="button"
          class="profile-link"
          @click="goTo('member-profile')"
        >
          회원 정보 수정
        </button>
      </div>

      <div class="drawer-actions">
        <button
          class="button history-button"
          type="button"
          @click="goTo('history')"
        >
          내 약 목록 전체 보기

          <AppIcon
            name="arrow-right"
            :size="18"
            aria-hidden="true"
          />
        </button>
      </div>

      <div class="drawer-list">
        <h3>내 약 목록</h3>

        <SavedHistory
          drawer-only
          @loaded="emit('close')"
        />
      </div>
    </template>

    <!-- 비회원 -->
    <div v-else class="guest-area">
      <span class="guest-icon" aria-hidden="true">
        <AppIcon name="bookmark" :size="34" />
      </span>

      <h3>저장한 약으로 다시 확인해 보세요.</h3>

      <p>
        로그인하면 먹고 있는 약을 내 약 목록에 저장하고
        다음 비교에 다시 사용할 수 있어요.
      </p>

      <button
        class="button guest-login"
        type="button"
        @click="goTo('login')"
      >
        로그인하기

        <AppIcon
          name="arrow-right"
          :size="18"
          aria-hidden="true"
        />
      </button>
    </div>
  </dialog>
</template>

<style scoped>
/* 사이드바 */

dialog {
  position: fixed;
  inset: 0 0 0 auto;

  width: var(--sidebar-width);
  max-width: 94vw;

  height: 100dvh;
  max-height: 100dvh;

  margin: 0;
  padding: 0 24px 32px;

  overflow-y: auto;
  overscroll-behavior: contain;

  border: none;
  border-radius: 24px 0 0 24px;

  background: var(--white);
  color: var(--ink);

  box-shadow: var(--shadow-modal);

  transform: translateX(100%);
  transition: transform .25s ease;
}

dialog.open {
  transform: none;
}

dialog::backdrop {
  background: rgb(23 31 58 / 36%);
  backdrop-filter: blur(3px);
}

/* 상단 제목 */

.drawer-heading {
  position: sticky;
  top: 0;

  z-index: 2;

  display: flex;
  align-items: center;
  justify-content: space-between;

  gap: 12px;

  padding: 22px 0;

  border-bottom: 1px solid var(--border-soft);

  background: var(--white);
}

.drawer-title,
.member-info {
  display: flex;
  align-items: center;

  min-width: 0;

  gap: 12px;
}

.drawer-title h2 {
  margin: 0;

  font-size: 23px;
  font-weight: var(--weight-bold);
  letter-spacing: var(--spacing-title);
}

/* 저장함 제목 바로가기 */
.drawer-title-link {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;

  min-height: 44px;
  padding: 0;

  border-radius: 8px;

  color: inherit;
  font: inherit;
  letter-spacing: inherit;
  text-decoration: none;

  cursor: pointer;

  transition: color 0.2s ease;
}

.drawer-title-link :deep(svg) {
  flex-shrink: 0;

  opacity: 0.7;

  transition:
    transform 0.2s ease,
    opacity 0.2s ease;
}

.drawer-title-link:hover {
  color: #4731bc;
}

.drawer-title-link:hover :deep(svg) {
  transform: translateX(3px);
  opacity: 1;
}

.drawer-title-link:focus-visible {
  outline: 3px solid #4731bc;
  outline-offset: 4px;
}

@media (prefers-reduced-motion: reduce) {
  .drawer-title-link,
  .drawer-title-link :deep(svg) {
    transition: none;
  }

  .drawer-title-link:hover :deep(svg) {
    transform: none;
  }
}
.drawer-icon,
.member-icon,
.guest-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 44px;
  height: 44px;

  border-radius: 15px;

  background: var(--p50);
  color: var(--p700);
}

/* 회원 정보 */

.member-area {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;

  gap: 10px;

  margin-top: 22px;
}

.member-icon {
  width: 40px;
  height: 40px;

  background: var(--mint-light);
  color: var(--mint-text);
}

.member-info strong {
  min-width: 0;

  font-size: 17px;
  font-weight: var(--weight-semibold);

  overflow-wrap: anywhere;
}

.profile-link {
  min-height: 44px;

  padding: 8px 12px;

  border: none;
  border-radius: var(--radius-full);

  background: transparent;
  color: var(--secondary);

  font-size: 14px;

  cursor: pointer;
  transition: .16s ease;
}

.profile-link:hover,
.profile-link:focus-visible {
  background: var(--p600);
  color: var(--white);
}

/* 저장 목록 */

.drawer-actions {
  margin-top: 18px;
}

.history-button {
  width: 100%;
  min-height: 48px;
}

.drawer-list {
  min-width: 0;

  margin-top: 26px;
}

.drawer-list h3 {
  margin: 0 0 16px;

  font-size: 18px;
  font-weight: var(--weight-semibold);
}

/* 비회원 */

.guest-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  min-height: 55dvh;

  padding: 36px 8px;

  text-align: center;
}

.guest-icon {
  width: 72px;
  height: 72px;

  border-radius: 24px;
}

.guest-area h3 {
  margin: 22px 0 10px;

  font-size: 20px;
  font-weight: var(--weight-bold);

  word-break: keep-all;
}

.guest-area p {
  margin: 0;

  color: var(--secondary);

  font-size: 15px;
  line-height: 1.8;

  word-break: keep-all;
}

.guest-login {
  margin-top: 26px;

  min-width: 160px;
}

/* 모바일 */

@media (max-width: 767px) {
  dialog {
    width: min(94vw, 420px);

    padding: 0 18px 28px;

    border-radius: 20px 0 0 20px;
  }

  .drawer-heading {
    padding: 16px 0;
  }

  .drawer-title h2 {
    font-size: 21px;
  }

  .member-info strong {
    font-size: 16px;
  }

  .profile-link {
    font-size: 13px;
  }

  .guest-area h3 {
    font-size: 18px;
  }
}
</style>