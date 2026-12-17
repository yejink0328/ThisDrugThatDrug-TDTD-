<script setup>
import { computed, onMounted, ref } from 'vue'
import { useMedStore } from '@/stores/useMedStore'
import { useAuthStore } from '@/stores/useAuthStore'
import AppIcon from '@/components/common/AppIcon.vue'
import logo from '@/assets/logo.png'
import kakaoLoginImage from '@/assets/kakao/kakao_login_light.png'
import { useRouter } from 'vue-router'
import { useToastStore } from '@/stores/useToastStore'

const router = useRouter()
const toast = useToastStore()
const logoutPending = ref(false) //로그아웃 버튼

const auth = useAuthStore()
const authLoading = ref(true) //로그인 여부 확인중(true), false는 확인 완료

onMounted(async () => {
  try {
    await auth.refresh()
  } catch {
    auth.member = null
  } finally {
    authLoading.value = false
  }
})

defineProps({
  sidebarOpen: { type: Boolean, default: false },
})
defineEmits(['open-sidebar'])

const med = useMedStore()
const count = computed(() => med.currentMeds.length)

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
  <header>
    <div class="header-inner">
      <RouterLink class="logo" to="/" aria-label="이약저약 처음 화면">
        <img :src="logo" width="56" height="56" alt="이약저약 로고" />
      </RouterLink>

      <div class="header-actions">
        <template v-if="!authLoading && auth.isLoggedIn">
          <span>{{ auth.member.displayName || '회원' }}님, 반갑습니다.</span>
          <button
            class="button ghost"
            type="button"
            :disabled="logoutPending"
            @click="signOut"
          >
            {{ logoutPending ? '로그아웃 중…' : '로그아웃' }}
          </button>
        </template>
        
        <RouterLink
          v-else-if="!authLoading && $route.name !== 'login'"
          :to="{ name: 'login' }"
        >
          <img :src="kakaoLoginImage" alt="카카오 로그인" width="100" height="50" />
        </RouterLink>

        <button
          class="icon-button"
          type="button"
          aria-label="저장한 복용약 사이드바 열기"
          aria-controls="sidebar"
          aria-haspopup="dialog"
          :aria-expanded="sidebarOpen"
          @click="$emit('open-sidebar')"
        >
          <AppIcon name="menu" />
        </button>
      </div>
    </div>
  </header>
</template>

<style scoped>
header {
  position: sticky;
  top: 0;
  z-index: 20;
  background: var(--white);
  border-bottom: 1px solid var(--border);
}
.header-inner {
  max-width: 1040px;
  margin: auto;
  padding: 8px 16px;
  display: flex;
  align-items: center;
  gap: 12px;
}

.logo {
  display: block;
  flex: none;
}
.logo img {
  display: block;
  width: 56px;
  height: 56px;
  object-fit: contain;
}
.header-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 2px;
}
.badge {
  padding: 4px 8px;
  background: var(--p50);
  color: var(--p500);
  font-size: 14px;
  line-height: 20px;
  font-weight: 500;
  white-space: nowrap;
}

@media (max-width: 560px) {
  .header-inner,
  .header-actions {
    gap: 8px;
  }
  .badge {
    padding: 4px;
  }
}
</style>