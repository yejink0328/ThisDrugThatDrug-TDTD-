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
  <section>
    <h1 class="page-title" tabindex="-1">로그인 확인 중</h1>
    <p role="status">잠시만 기다려 주세요.</p>
  </section>
</template>