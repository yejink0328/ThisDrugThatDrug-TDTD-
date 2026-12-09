<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { consumeKakaoState } from '@/utils/kakaoAuth'

const route = useRoute() //route: 현재 주소 읽기
const router = useRouter() // router: 다른 주소로 이동 or 현재 주소 바꾸기

const message = ref('카카오 인증 응답을 확인하고 있어요.')

function singleString(value) {
  return typeof value === 'string' ? value : ''
}

//콜백 화면 처음 표시될때 실행
onMounted(async () => {
  const code = singleString(route.query.code)
  const error = singleString(route.query.error)
  const state = singleString(route.query.state)

  try {
    const validState = consumeKakaoState(state)

    if (!validState) {
      message.value =
        '인증 요청을 확인할 수 없거나 시간이 지났어요. 처음부터 다시 시도해 주세요.'
    } else if (error === 'access_denied') {
      message.value = '카카오 로그인을 취소했어요.'
    } else if (error) {
      message.value =
        '카카오 인증 중 오류가 발생했어요. 다시 시도해 주세요.'
    } else if (!code) {
      message.value =
        '인가 코드가 없어요. 처음부터 다시 시도해 주세요.'
    } else {
      message.value =
        '카카오 인가 코드 수신을 확인했어요. 서비스 로그인은 백엔드 연결 후 지원합니다.'
    }
  } catch {
    message.value =
      '브라우저 저장소를 사용할 수 없어요. 브라우저 설정을 확인해 주세요.'
  } finally {
    await router.replace({
      name: 'kakao-callback',
      query: {},
      hash: '',
    })
  }
})
</script>

<template>
  <section aria-labelledby="callback-title">
    <h1 id="callback-title" class="page-title" tabindex="-1">
      카카오 인증 결과
    </h1>

    <p role="status">{{ message }}</p>

    <div class = "buttons">

    <RouterLink class="button" :to="{ name: 'login' }">
      로그인 화면으로
    </RouterLink>
    <RouterLink class="button" :to="{ name: 'register' }">
      메인 화면으로
    </RouterLink>
    

    </div>

  </section>
  
</template>