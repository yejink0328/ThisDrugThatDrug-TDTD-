import { nextTick } from 'vue'
import { createRouter, createWebHistory, START_LOCATION } from 'vue-router'
import { useMedStore } from '@/stores/useMedStore'
import { useAuthStore } from '@/stores/useAuthStore' //로그인 전용 페이지
import { useToastStore } from '@/stores/useToastStore' //로그인 전용 페이지
import RegisterView from '@/views/RegisterView.vue'
import MapView from '@/views/MapView.vue'
import ResultView from '@/views/ResultView.vue'
import HistoryView from '@/views/HistoryView.vue'
import LoginView from '@/views/LoginView.vue'
import MemberProfileView from '@/views/MemberProfileView.vue'
import KakaoCallbackView from '@/views/KakaoCallbackView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/', name: 'register', component: RegisterView },
    { path: '/map', name: 'map', component: MapView },
    {
      path: '/result',
      name: 'result',
      component: ResultView,
      // 새로고침으로 상태가 사라진 채 들어오면 처음 화면으로 돌려보냅니다.
      beforeEnter: () => {
        const med = useMedStore()
        return med.canCheck ? true : { name: 'register' }
      },
    },

    // 저장 기록: 로그인 필요
{
  path: '/history',
  name: 'history',
  component: HistoryView,
  meta: { requiresAuth: true },
},

// 로그인 화면: 누구나 접근 가능
{
  path: '/login',
  name: 'login',
  component: LoginView,
},

    {
      path: '/auth/kakao/callback',
      name: 'kakao-callback',
      component: KakaoCallbackView,
    },
  
    {
      path: '/member/profile',
      name: 'member-profile',
      component: MemberProfileView,
      meta: { requiresAuth: true },
    },
    { path: '/:pathMatch(.*)*', redirect: { name: 'register' } },
  ],
})

// 로그인 전용 화면 진입 전 세션 확인
router.beforeEach(async to => {
  if (!to.meta.requiresAuth) return true

  const auth = useAuthStore()
  const toast = useToastStore()

  try {
    if (await auth.refresh()) return true

    toast.show('로그인이 필요해요. 다시 로그인해 주세요.')
  } catch {
    toast.show('로그인 상태를 확인하지 못했어요.')
  }

  return { name: 'register' }
})

// 화면이 바뀌면 제목(h1)으로 포커스를 옮깁니다. (프로토타입의 show() 동작)
router.afterEach((to, from) => {
  if (from === START_LOCATION) return // 첫 접속에서는 옮기지 않음

  nextTick(() => {
    document.querySelector('main h1')?.focus({ preventScroll: true })
  })
})

export default router
