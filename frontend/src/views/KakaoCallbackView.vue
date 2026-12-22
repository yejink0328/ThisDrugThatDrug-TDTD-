<script setup>
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/useAuthStore'
import { useToastStore } from '@/stores/useToastStore'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const toast = useToastStore()

onMounted(async () => {
  try {
    if (route.query.error) {
      throw new Error('카카오 로그인에 실패했어요.')
    }

    // 세션이 생성됐는지 확인
    const member = await auth.refresh()

    if (!member) {
      throw new Error('로그인 세션이 없어요. 다시 로그인해 주세요.')
    }

    toast.show('로그인했어요.')
  } catch (error) {
    toast.show(
      error.response
        ? '로그인 상태를 확인하지 못했어요.'
        : error.message || '로그인에 실패했어요.',
    )
  } finally {
    await router.replace({ name: 'register' })
  }
})
</script>

<template>
  <section
    class="callback-page"
    aria-labelledby="callback-title"
  >
    <div class="panel callback-card">
      <span
        class="loading-spinner"
        aria-hidden="true"
      ></span>

      <h1 id="callback-title" tabindex="-1">
        로그인 확인 중
      </h1>

      <p role="status">
        잠시만 기다려 주세요.
      </p>
    </div>
  </section>
</template>

<style scoped>
.callback-page {
  display: grid;
  place-items: center;

  min-height: 65dvh;
}

.callback-card {
  display: flex;
  flex-direction: column;
  align-items: center;

  width: 100%;
  max-width: 440px;

  padding: 60px 24px;

  border-radius: var(--radius-hero);

  text-align: center;
}

.loading-spinner {
  width: 48px;
  height: 48px;

  border: 5px solid var(--p100);
  border-top-color: var(--p500);
  border-radius: 50%;

  animation: spin .8s linear infinite;
}

.callback-card h1 {
  margin: 24px 0 10px;

  color: var(--ink);

  font-size: 24px;
  font-weight: var(--weight-bold);
}

.callback-card p {
  margin: 0;

  color: var(--secondary);

  font-size: 16px;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}

@media (max-width: 767px) {
  .callback-card {
    padding: 48px 20px;
  }

  .callback-card h1 {
    font-size: 21px;
  }
}
</style>