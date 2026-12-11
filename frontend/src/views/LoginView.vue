<!-- //로그인화면 -->
<script setup>
import { startKakaoLogin } from '@/api/authApi'
</script>

<template>
  <section aria-labelledby="login-title">
    <h1 id="login-title" class="page-title" tabindex="-1">
      로그인
    </h1>

    <button class="button" type="button" @click="startKakaoLogin">
      카카오 로그인
    </button>

    <RouterLink :to="{ name: 'register' }">
      메인 화면으로
    </RouterLink>
  </section>
</template>