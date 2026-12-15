<!-- //로그인화면 -->
<script setup>
import { startKakaoLogin } from '@/api/authApi'
import kakaoLoginImage from '@/assets//kakao/kakao_login_block.png'
import { ref } from 'vue'

const rememberLogin = ref(false)
</script>

<template>
  <section class="login-page"aria-labelledby="login-title">


    <button class="kakaoLoginImage" type="button" @click="startKakaoLogin(rememberLogin)">
      <img :src="kakaoLoginImage" alt="카카오 로그인" />
    </button>
    <label>
      <input v-model="rememberLogin" type="checkbox" />
      로그인 상태 유지 (30일)
    </label>
  </section>
</template>

<style scoped>
.kakaoLoginImage {
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}
.login-page {
  display: grid;
  place-content: center;
  justify-items: center;
}

</style>