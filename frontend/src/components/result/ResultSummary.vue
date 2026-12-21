<script setup>
// 부모 화면이 넘긴 후보약 이름과 전체 판정을 표시합니다.
defineProps({
  candidateName: { type: String, required: true },
  highestLevel: { type: String, required: true },
})

// 결과 표시에는 API의 단계만 사용하고, 약 조합 규칙은 서버(DUR 정보)에서 처리합니다.
const resultTitles = {
  dg: 'DUR 정보에서 위험 항목이 확인됐어요',
  wn: '주의가 필요한 항목이 확인됐어요',
  ca: '참고할 항목이 확인됐어요',
  ok: 'DUR 정보에서는 해당되지 않아요',
}
</script>

<template>
  <section class="panel summary" :class="highestLevel">
    <p class="caption">확인 결과 · {{ candidateName }}</p>
    <h2>{{ resultTitles[highestLevel] }}</h2>
    <p>식약처 DUR 정보를 바탕으로 한 결과예요. 해당되는 항목이 없어도 두 약을 함께 먹어도 된다는 뜻은 아니에요.</p>
  </section>
</template>

<style scoped>
.summary {
  border: 0;
  border-left: 4px solid var(--level, var(--border));
  background: var(--light, var(--bg));
  color: var(--text, var(--body));
}
.summary.ok {
  --level: var(--p300);
  --light: var(--p50);
}
.summary h2 {
  margin-block: 8px;
  color: inherit;
}
.summary .caption {
  color: inherit;
  font-weight: 500;
}
</style>
