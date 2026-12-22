<script setup>
import { ref } from 'vue'

import { useAuthStore } from '@/stores/useAuthStore'
import { startKakaoLogin } from '@/api/authApi'

import kakaoLoginImage from '@/assets/kakao/kakao_login_block.png'
import logoSymbol from '@/assets/images/logo-symbol.svg'

import AppIcon from '@/components/common/AppIcon.vue'

const rememberLogin = ref(false)
const auth = useAuthStore()
</script>

<template>
  <section
    class="login-page"
    aria-labelledby="login-title"
  >
    <div class="panel login-card">
      <!-- 브랜드 -->
      <div class="login-brand">
        <img
          :src="logoSymbol"
          alt=""
          width="72"
          height="48"
        />

        <span>이약저약</span>
      </div>

      <!-- 로그인 설명 -->
      <h1 id="login-title" tabindex="-1">
        로그인
      </h1>

      <p class="login-description">
        자주 복용하는 약을 저장하고<br />
        다음에도 간편하게 비교해 보세요.
      </p>

      <!-- 카카오 로그인 -->
      <button
        class="kakao-login"
        type="button"
        :disabled="auth.logoutRequired"
        @click="startKakaoLogin(rememberLogin)"
      >
        <img
          :src="kakaoLoginImage"
          alt="카카오 로그인"
        />
      </button>

      <!-- 로그인 유지 -->
      <label class="remember-login">
        <input
          v-model="rememberLogin"
          type="checkbox"
        />

        <span>로그인 상태 유지 (30일)</span>
      </label>

      <!-- 메인으로 이동 -->
      <RouterLink
        class="home-link"
        :to="{ name: 'register' }"
      >
        <AppIcon
          name="arrow-left"
          :size="18"
          aria-hidden="true"
        />

        처음 화면으로
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;

  min-height: calc(100dvh - var(--header-height) - 160px);

  padding-block: 24px;
}

.login-card {
  display: flex;
  flex-direction: column;
  align-items: center;

  width: 100%;
  max-width: 460px;

  padding: 52px 42px;

  border-radius: var(--radius-hero);

  text-align: center;
}

/* 브랜드 */

.login-brand {
  display: flex;
  align-items: center;
  justify-content: center;

  gap: 8px;
}

.login-brand img {
  display: block;

  object-fit: contain;
}

.login-brand span {
  color: var(--ink);

  font-size: 28px;
  font-weight: var(--weight-extrabold);
  letter-spacing: var(--spacing-title);
}

/* 제목 */

.login-card h1 {
  margin: 30px 0 12px;

  color: var(--ink);

  font-size: 28px;
  font-weight: var(--weight-bold);
}

.login-description {
  margin: 0;

  color: var(--secondary);

  font-size: 16px;
  line-height: 1.8;

  word-break: keep-all;
}

/* 카카오 로그인 이미지 */

.kakao-login {
  display: block;

  width: 100%;
  max-width: 300px;

  margin-top: 32px;
  padding: 0;

  border: none;
  border-radius: 10px;

  background: transparent;

  cursor: pointer;

  transition:
    transform var(--transition-fast),
    box-shadow var(--transition-fast);
}

.kakao-login img {
  display: block;

  width: 100%;
  height: auto;
}

.kakao-login:hover {
  transform: translateY(-2px);

  box-shadow: 0 6px 18px rgb(100 85 0 / 12%);
}

.kakao-login:active {
  transform: scale(.98);
}

/* 로그인 유지 */

.remember-login {
  display: flex;
  align-items: center;

  min-height: 44px;

  gap: 9px;

  margin-top: 12px;

  color: var(--secondary);

  font-size: 14px;

  cursor: pointer;
}

.remember-login input {
  width: 18px;
  height: 18px;

  margin: 0;

  accent-color: var(--p600);

  cursor: pointer;
}

/* 처음 화면 */

.home-link {
  display: inline-flex;
  align-items: center;

  min-height: 44px;

  gap: 6px;

  margin-top: 18px;

  color: var(--secondary);

  font-size: 14px;

  text-decoration: none;
}

.home-link:hover {
  color: var(--p700);
}

@media (max-width: 767px) {
  .login-page {
    min-height: calc(100dvh - var(--header-height) - 100px);

    padding-block: 12px;
  }

  .login-card {
    padding: 40px 24px;

    border-radius: 24px;
  }

  .login-brand img {
    width: 60px;
    height: 40px;
  }

  .login-brand span {
    font-size: 25px;
  }

  .login-card h1 {
    font-size: 24px;
  }

  .login-description {
    font-size: 15px;
  }

  .kakao-login {
    margin-top: 26px;
  }
}
</style>