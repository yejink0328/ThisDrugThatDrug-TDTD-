<script setup>
import LevelTag from '@/components/common/LevelTag.vue'

// 두 약의 조합 결과를 표시합니다.
// 표시항목: 조합정보가 없는 경우, 위험, 주의, 참고 항목이 있는 경우, 주의정보가 없는 경우
defineProps({
  pair: { type: Object, required: true },
  candidateName: { type: String, required: true },
})
</script>

<template>
  <article
    class="pair"
    :class="pair.level"
  >
    <div class="pair-top">
      <span v-if="pair.level === 'ok'" class="unconfirmed-tag">DUR 정보에서는 해당되지 않아요.</span>
      <LevelTag v-else :level="pair.level" />
      <h3 class="med-name">{{ pair.medicine.name }} + {{ candidateName }}</h3>
    </div>
    <p v-if="pair.level === 'ok'">이 조합이 안전하다는 뜻은 아니에요. 복용 전 의사·약사와 상담해 주세요.</p>
    <p v-else>{{ pair.message }}</p>
  </article>
</template>

<style scoped>
.pair {
  padding: 16px;
  border: 1px solid var(--border);
  border-left: 4px solid var(--level, var(--border));
  background: var(--white);
}
.pair.ok {
  --level: var(--p300);
}
.pair-top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-bottom: 8px;
}
.pair .med-name {
  font-size: 16px;
  line-height: 24px;
  font-weight: 700;
}
.unconfirmed-tag {
  padding: 4px 12px;
  background: var(--p50);
  color: var(--caution-text);
  font-size: 14px;
  line-height: 20px;
  font-weight: 700;
}
</style>
