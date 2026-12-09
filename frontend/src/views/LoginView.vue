<!-- 로그인 테스트 화면 -->

<script setup>
import { ref } from 'vue'
import { startKakaoLogin } from '@/utils/kakaoAuth'

const errorMessage = ref('')
const pending = ref(false)

function login() {
  if (pending.value) return

  pending.value = true
  errorMessage.value = ''

  try {
    startKakaoLogin()
  } catch (error) {
    pending.value = false
    errorMessage.value =
      error instanceof Error
        ? error.message
        : '카카오 인증을 시작하지 못했어요.'
  }
}
</script>

<template>
  <section aria-labelledby="login-title">
    <h1 id="login-title" class="page-title" tabindex="-1">
      카카오 로그인 연동 테스트
    </h1>

    <p class="lead">
      카카오 인증 응답을 확인하는 개발용 화면입니다.
      서비스 로그인은 백엔드 연결 후 지원합니다.
    </p>

    <button
      type="button"
      class="button"
      :disabled="pending"
      @click="login"
    >
      {{ pending ? '카카오로 이동 중…' : '카카오 인증 시작' }}
    </button>

    <p v-if="errorMessage" role="alert">
      {{ errorMessage }}
    </p>

    <p>
      <RouterLink :to="{ name: 'register' }">
        처음 화면으로
      </RouterLink>
    </p>
  </section>
</template>