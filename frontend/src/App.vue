<script setup>
import { onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'

import AppHeader from '@/components/common/AppHeader.vue'
import AppToast from '@/components/common/AppToast.vue'
import SavedSidebar from '@/components/saved/SavedSidebar.vue'

import { useSavedStore } from '@/stores/useSavedStore'
import { useAuthStore } from '@/stores/useAuthStore'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'

const auth = useAuthStore()
const med = useMedStore()
const toast = useToastStore()

// 로그인 상태에 따라 회원별 저장 목록을 관리합니다.
useSavedStore()

const route = useRoute()
const sidebarOpen = ref(false)

// 기존 로그인 회원이 로그아웃하거나 다른 계정으로 변경된 경우
watch(
  () => auth.member?.memberId,
  (currentId, previousId) => {
    // 최초 로그인 및 비회원 상태에서는 기존 선택을 유지합니다.
    if (previousId == null || previousId === currentId) return

    // 이전 회원의 복약정보를 제거합니다.
    med.reset()

    // 저장함과 이전 알림을 초기화합니다.
    sidebarOpen.value = false
    toast.visible = false
    toast.message = ''
  },
  { flush: 'sync' },
)

async function retryLogout() {
  if (!auth.logoutRequired || auth.signingOut) return
  try {
    await auth.signOut()
    toast.show('로그아웃이 완료됐어요.')
  } catch { /* 재시도 안내 유지 */ }
}

onMounted(() => window.addEventListener('online', retryLogout))
onUnmounted(() => window.removeEventListener('online', retryLogout))

// 화면 이동 시 사이드바 닫기
watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  },
)
</script>

<template>
  <a class="skip" href="#main">본문으로 바로가기</a>
  <AppHeader :sidebar-open="sidebarOpen" @open-sidebar="sidebarOpen = true" />
  <main id="main" tabindex="-1">
    <div v-if="auth.logoutRequired" class="logout-alert" role="status">
      <span v-if="auth.signingOut">로그아웃 중이에요.</span>
      <template v-else>
        이 화면에서 회원 정보를 지웠지만 서버 로그아웃은 확인되지 않았어요. 연결을 확인하고 다시 시도해 주세요.
        <button class="button" type="button" @click="retryLogout">로그아웃 재시도</button>
      </template>
    </div>
    <RouterView />
  </main>
  <SavedSidebar :open="sidebarOpen" @close="sidebarOpen = false" />
  <AppToast />
</template>

<style scoped>
.logout-alert {
  background: #fff4de;
  color: #783c00;
  padding: 1rem;
  margin-bottom: 1rem;
  border-radius: 1rem;
}

main {
  width: 100%;

  max-width: calc(
    var(--content-width) + var(--page-padding) * 2
  );

  min-width: 0;

  margin-inline: auto;

  padding:
    var(--space-11)
    var(--page-padding)
    var(--space-16);

  scroll-margin-top: var(--header-height);
}

@media (max-width: 1023px) {
  main {
    padding-top: var(--space-8);
    padding-bottom: var(--space-12);
  }
}

@media (max-width: 767px) {
  main {
    padding-top: var(--space-5);
    padding-bottom: var(--space-10);
  }
}
</style>
