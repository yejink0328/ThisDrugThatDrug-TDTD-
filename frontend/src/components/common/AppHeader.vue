<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { useAuthStore } from '@/stores/useAuthStore'
import { useToastStore } from '@/stores/useToastStore'

import AppIcon from '@/components/common/AppIcon.vue'
import logoSymbol from '@/assets/images/logo-symbol.svg'

//라우터
const route = useRoute()
const router = useRouter()

//상태관리
const toast = useToastStore()
const auth = useAuthStore()

//로그인 상태 확인 및 로그아웃처리
const logoutPending = ref(false) //로그아웃 버튼
const authLoading = ref(true) //로그인 여부 확인중(true), false는 확인 완료

// 최초 화면 진입 시 로그인 상태 확인
onMounted(async () => {
  try {
    await auth.refresh()
  } catch {
    auth.member = null
  } finally {
    authLoading.value = false
  }
})

// 부모 컴포넌트에서 전달받는 사이드바 상태
defineProps({
  sidebarOpen: { type: Boolean, default: false },
})


// 부모 컴포넌트에 전달할 이벤트
const emit = defineEmits(['open-sidebar'])

// 현재 병용 주의사항 메뉴가 활성화되어 있는지 확인
const isCheckPage = computed(() => {
  return ['register', 'result'].includes(route.name)
})

// 현재 저장한 조합 메뉴가 활성화되어 있는지 확인
const isHistoryPage = computed(() => {
  return route.name === 'history'
})

// 회원 이름
const displayName = computed(() => {
  return auth.member?.displayName || '회원'
})

// 저장한 조합 메뉴 선택
function openHistory() {
  if (auth.isLoggedIn) {
    router.push({ name: 'history' })
    return
  }

  // 비회원은 기존 로그인 안내 사이드바 열기
  emit('open-sidebar')
}

///로그아웃

async function signOut() {
  if (logoutPending.value) return

  logoutPending.value = true
  try {
    await auth.signOut()
    toast.show('로그아웃 되었습니다.')
    await router.replace({ name: 'register' })
  } catch {
    toast.show('로그아웃하지 못했어요. 다시 시도해 주세요.')
  } finally {
    logoutPending.value = false
  }
}

</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <!-- 브랜드 로고 -->
      <RouterLink class="brand" :to="{ name: 'register' }" aria-label="이약저약 처음 화면">
        <img
          :src="logoSymbol"
          class="brand-symbol"
          width="68"
          height="44"
          alt=""
        />
        <span class="brand-name">이약저약</span>
      </RouterLink>


      <!-- PC 내비게이션 -->
      <nav
        class="header-nav"
        aria-label="주요 메뉴"
      >
        <RouterLink
          class="nav-item"
          :class="{ active: isCheckPage }"
          :to="{ name: 'register' }"
        >
          병용 주의사항
        </RouterLink>

        <button
          type="button"
          class="nav-item"
          :class="{ active: isHistoryPage }"
          :aria-current="isHistoryPage ? 'page' : undefined"
          :disabled="authLoading"
          @click="openHistory"
        >
          저장한 조합
        </button>
      </nav>
      
      <!-- 우측 사용자 메뉴 -->
      <div class="header-actions">
        
        <!-- 로그인 상태 확인 중 -->
        <span
          v-if="authLoading"
          class="sr-only"
          role="status"
        >
          로그인 상태 확인 중
        </span>

      <!-- 로그인 회원 -->
        <template v-else-if="auth.isLoggedIn">

          <!-- 회원 정보 -->
          <RouterLink
            class="user-profile"
            :to="{ name: 'member-profile' }"
            :aria-label="`${displayName}님 회원 정보 수정`"
          >
            <span class="user-avatar">
              <AppIcon
                name="user"
                :size="22"
              />
            </span>

            <span
              class="user-name"
              :title="displayName"
            >
              {{ displayName }} 님
            </span>
          </RouterLink>


          <!-- 로그아웃 -->
          <button
            type="button"
            class="button auth-button"
            :disabled="logoutPending"
            @click="signOut"
          >
            {{ logoutPending ? '로그아웃 중…' : '로그아웃' }}
          </button>

        </template>


        <!-- 비로그인 회원 -->
        <RouterLink
          v-else-if="
            route.name !== 'login' &&
            route.name !== 'kakao-callback'
          "
          class="button auth-button"
          :to="{ name: 'login' }"
        >
          로그인
        </RouterLink>


        <!-- 저장한 복용약 사이드바 -->
        <button
          class="icon-button bookmark-button"
          type="button"
          aria-label="저장한 복용약 사이드바 열기"
          aria-controls="sidebar"
          aria-haspopup="dialog"
          :aria-expanded="sidebarOpen"
          @click="emit('open-sidebar')"
        >
          <AppIcon name="bookmark" :size="21" />
        </button>
      </div>
    </div>
  </header>
</template>

<style scoped>
/* =========================================
   01. 헤더 전체 영역
   ========================================= */

.app-header {
  position: sticky;
  top: 0;
  z-index: var(--z-header);

  width: 100%;

  background: var(--white);
  border-bottom: 1px solid var(--border);
}

.header-inner {
  display: flex;
  align-items: center;

  width: 100%;

  max-width: calc(
    var(--content-width) + var(--page-padding) * 2
  );

  min-height: var(--header-height);

  margin-inline: auto;
  padding-inline: var(--page-padding);

  gap: 40px;
}


/* =========================================
   02. 브랜드 로고
   ========================================= */

.brand {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;
  gap: 6px;

  color: var(--ink);
  text-decoration: none;

  border-radius: var(--radius-sm);
}

.brand-symbol {
  display: block;

  width: 68px;
  height: 44px;

  flex-shrink: 0;

  object-fit: contain;

  filter: drop-shadow(
    0 1px 2px rgba(64, 61, 163, 0.09)
  );

  transition: transform var(--transition-normal);
}

.brand-name {
  position: relative;
  top: -1px;

  color: var(--ink);

  font-size: 24px;
  font-weight: var(--weight-extrabold);
  line-height: 1;
  letter-spacing: -0.2px;

  white-space: nowrap;
}

@media (hover: hover) and (pointer: fine) {
  .brand:hover .brand-symbol {
    transform: translateY(-1px);
  }
}


/* =========================================
   03. PC 내비게이션
   ========================================= */

.header-nav {
  display: flex;
  align-items: stretch;
  align-self: stretch;

  gap: 30px;

  flex-shrink: 0;
}

.nav-item {
  position: relative;

  display: inline-flex;
  align-items: center;
  justify-content: center;

  padding: 0 2px;

  border: 0;
  background: transparent;

  color: var(--secondary);

  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: var(--line-normal);

  text-decoration: none;
  white-space: nowrap;

  transition: color var(--transition-fast);
}


/* 메뉴 하단 밑줄 */

.nav-item::after {
  content: "";

  position: absolute;
  right: 0;
  bottom: -1px;
  left: 0;

  height: 3px;

  border-radius: 3px 3px 0 0;

  background: var(--p700);

  transform: scaleX(0);
  transform-origin: center;

  transition: transform var(--transition-normal);
}


/* 현재 활성화된 메뉴 */

.nav-item.active {
  color: var(--p700);
  font-weight: var(--weight-bold);
}

.nav-item.active::after {
  transform: scaleX(1);
}


/* 메뉴 Hover */

@media (hover: hover) and (pointer: fine) {
  .nav-item:not(:disabled):hover {
    color: var(--p600);
  }

  .nav-item:not(.active):not(:disabled):hover::after {
    background: var(--p300);
    transform: scaleX(1);
  }
}


/* =========================================
   04. 우측 사용자 메뉴
   ========================================= */

.header-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;

  min-width: 0;

  margin-left: auto;

  gap: var(--space-5);
}


/* =========================================
   05. 사용자 프로필
   ========================================= */

.user-profile {
  display: inline-flex;
  align-items: center;

  min-width: 0;

  gap: var(--space-3);

  color: var(--body);
  text-decoration: none;

  border-radius: var(--radius-full);

  transition: color var(--transition-fast);
}

.user-avatar {
  display: inline-grid;
  place-items: center;

  width: 44px;
  height: 44px;

  flex-shrink: 0;

  background: var(--p100);
  color: var(--button-text);

  border-radius: var(--radius-circle);

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast);
}

.user-name {
  display: block;

  min-width: 0;
  max-width: 140px;

  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
}

@media (hover: hover) and (pointer: fine) {
  .user-profile:hover {
    color: var(--p600);
  }

  .user-profile:hover .user-avatar {
    background: var(--p600);
    color: var(--white);
  }
}


/* =========================================
   06. 로그인 및 로그아웃 버튼
   ========================================= */

.auth-button {
  flex-shrink: 0;

  min-height: var(--button-height);
  padding-inline: 20px;

  font-size: 15px;
  font-weight: var(--weight-semibold);

  white-space: nowrap;
}


/* =========================================
   07. 저장한 복용약 버튼
   ========================================= */

.bookmark-button {
  flex-shrink: 0;

  width: 44px;
  height: 44px;

  background: var(--p100);
  color: var(--button-text);

  border-radius: var(--radius-circle);
}

.bookmark-button[aria-expanded="true"] {
  background: var(--p600);
  color: var(--white);
}


/* =========================================
   08. 태블릿
   ========================================= */

@media (max-width: 1023px) {
  .header-inner {
    gap: var(--space-6);
  }

  .header-nav {
    gap: var(--space-5);
  }

  .header-actions {
    gap: var(--space-3);
  }

  .brand-symbol {
    width: 58px;
    height: 38px;
  }

  .brand-name {
    font-size: 22px;
  }

  .nav-item {
    font-size: 15px;
  }

  .user-name {
    max-width: 90px;
    font-size: 15px;
  }

  .user-avatar {
    width: 40px;
    height: 40px;
  }

  .auth-button {
    padding-inline: 16px;
  }
}


/* =========================================
   09. 작은 태블릿
   ========================================= */

@media (min-width: 768px) and (max-width: 880px) {
  .user-name {
    display: none;
  }

  .user-profile {
    flex-shrink: 0;
  }
}


/* =========================================
   10. 모바일
   ========================================= */

@media (max-width: 767px) {
  .header-inner {
    justify-content: space-between;
    gap: var(--space-2);
  }

  .brand {
    gap: 4px;
  }

  .brand-symbol {
    width: 47px;
    height: 32px;
  }

  .brand-name {
    font-size: 19px;
    letter-spacing: -0.3px;
  }

  .header-nav {
    display: none;
  }

  .user-profile {
    display: none;
  }

  .header-actions {
    gap: var(--space-2);
  }

  .auth-button {
    min-height: 40px;
    padding: 8px 15px;

    font-size: var(--font-sm);
  }

  .bookmark-button {
    width: 40px;
    height: 40px;
  }
}


/* =========================================
   11. 소형 모바일
   ========================================= */

@media (max-width: 375px) {
  .header-inner {
    gap: 6px;
  }

  .brand-symbol {
    width: 42px;
    height: 30px;
  }

  .brand-name {
    font-size: 18px;
  }

  .header-actions {
    gap: 6px;
  }

  .auth-button {
    padding-inline: 12px;
    font-size: 13px;
  }
}
</style>