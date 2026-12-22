<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppHeader from '@/components/common/AppHeader.vue'
import AppToast from '@/components/common/AppToast.vue'
import SavedSidebar from '@/components/saved/SavedSidebar.vue'
import { useSavedStore } from '@/stores/useSavedStore'

// 로그인 상태가 바뀔 때 회원별 목록을 초기화하고 다시 조회합니다.
useSavedStore()

const route = useRoute()
const sidebarOpen = ref(false)

// 화면(주소)이 바뀌면 사이드바를 닫습니다.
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
    <RouterView />
  </main>
  <SavedSidebar :open="sidebarOpen" @close="sidebarOpen = false" />
  <AppToast />
</template>

<style scoped>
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
