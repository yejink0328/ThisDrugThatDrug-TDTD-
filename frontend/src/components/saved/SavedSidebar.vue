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
    <div class="drawer-heading">
      <h2 id="sidebar-title">저장한 복용약</h2>
      <button
        class="icon-button"
        type="button"
        aria-label="사이드바 닫기"
        autofocus
        @click="emit('close')"
      >
        <AppIcon name="close" />
      </button>
    </div>
  <template v-if="auth.isLoggedIn">
    <div class="drawer-actions">
      <button class="button ghost" type="button" @click="goTo('history')">
        상세 내역 페이지로 이동
      </button>
      <button class="button ghost" type="button" @click="goTo('member-profile')">
        회원 정보 수정
      </button>
    </div>

    <div class="drawer-list">
      <!-- 상세 내역과 같은 저장 목록을 표시하고, 약을 적용하면 사이드바를 닫습니다. -->
      <SavedHistory drawer-only @loaded="emit('close')" />
    </div>
    </template>
    <p v-else class="caption">
      로그인하면 원하는 복용약 조합을 저장하고, 나중에 다시 불러올 수 있어요.
    </p>
  </dialog>
</template>

<style scoped>
dialog {
  position: fixed;
  inset: 0 0 0 auto;
  width: 320px;
  max-width: 88vw;
  height: 100dvh;
  max-height: 100%;
  margin: 0;
  padding: 16px;
  overflow: auto;
  background: var(--white);
  color: var(--body);
  border: 0;
  border-left: 1px solid var(--border);
  transform: translateX(100%);
  transition: transform .2s;
}
dialog.open {
  transform: none;
}
dialog::backdrop {
  background: rgba(32, 32, 39, .45);
}
.drawer-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding-bottom: 16px;
  margin-bottom: 16px;
  border-bottom: 1px solid var(--border);
}
.drawer-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.drawer-actions button {
  flex: 1 0 auto;
  padding-inline: 8px;
}
.drawer-list {
  margin-top: 24px;
  display: grid;
  gap: 16px;
}
</style>
