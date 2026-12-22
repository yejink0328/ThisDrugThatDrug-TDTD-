<script setup>
import { computed } from 'vue'
import { LEVELS } from '@/data/rules'

const props = defineProps({
  level: {
    type: String,
    required: true, // 'dg' | 'wn' | 'ca' | 'ok'
    validator: value => value in LEVELS,
  },
})

// 조회 정보가 없는 상태를 안전하다고 표현하지 않도록 처리
const label = computed(() => {
  if(props.level === 'ok') return '주의 정보 없음'
  return LEVELS[props.level]?.label ?? '확인 필요'
  })
</script>

<template>
  <span class="tag" :class="level">{{ label }}</span>
</template>

<style scoped>
.tag {
display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  min-height: 30px;
  padding: 5px 11px;
  border-radius: 9px;
  background: var(--light, var(--p50));
  color: var(--text, var(--p700));
  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  line-height: 1.4;
  letter-spacing: var(--spacing-caption);
  white-space: nowrap;
}
@media (max-width: 767px) {
  .tag {
    min-height: 28px;

    padding: 4px 9px;

    border-radius: 8px;

    font-size: 13px;
  }
}
</style>