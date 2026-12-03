<script setup>
// 부모 화면이 넘긴 후보약 이름과 전체 판정을 표시합니다.
defineProps({
  candidateName: { type: String, required: true },
  highestLevel: { type: String, required: true },
})

// 결과 표시에는 기존 API의 단계만 사용하고, 약 조합 규칙은 API에서 처리합니다.
const resultTitles = {
  dg: '샘플에서 위험 항목이 조회됐어요',
  wn: '샘플에서 주의 항목이 조회됐어요',
  ca: '샘플에서 참고 항목이 조회됐어요',
  ok: '샘플에서 주의 항목이 조회되지 않았어요',
}
</script>

<template>
  <section class="panel summary" :class="highestLevel">
    <p class="caption">샘플 조회 · {{ candidateName }}</p>
    <h2>{{ resultTitles[highestLevel] }}</h2>
    <p>이 결과는 시연용 약 조합 데이터로 확인한 내용이에요. 주의 항목이 표시되지 않아도 두 약을 함께 먹어도 된다는 뜻은 아니에요.</p>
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
