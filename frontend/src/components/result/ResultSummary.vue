<script setup>
import { computed } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'

const props = defineProps({
  candidateName: {
    type: String,
    required: true,
  },

  highestLevel: {
    type: String,
    required: true,
  },

  pairs: {
    type: Array,
    default: () => [],
  },
})



// 단계별 기본문구
const resultTitles = {
  dg: '반드시 확인해야 할 주의사항이 있어요',
  wn: '함께 복용하기 전 확인이 필요해요',
  ca: '추가로 확인할 정보가 있어요',
  ok: '확인한 범위에서 주의사항이 조회되지 않았어요',
}

// 단계별 아이콘
const resultIcons = {
  dg: 'danger',
  wn: 'warning',
  ca: 'info',
  ok: 'info',
}

// 가장 높은 단계에 해당하는 상세 정보
const highestFindings = computed(() =>
  props.pairs
    .filter(pair => pair.level === props.highestLevel)
    .flatMap(pair => pair.findings ?? [])
    .filter(item => item.level === props.highestLevel),
)

// 조회 원인에 따른 대문 문구
const resultTitle = computed(() => {
  const findings = highestFindings.value

  const fallback =
    resultTitles[props.highestLevel] ??
    '조합별 조회 결과를 확인해 주세요'

  if (!findings.length || props.highestLevel === 'ok') {
    return fallback
  }

  if (
    findings.every(item =>
      item.type === 'CONTRAINDICATION'
    )
  ) {
    return '병용금기 항목이 조회됐어요'
  }

  if (
    findings.every(item =>
      item.type === 'INGREDIENT_DUPLICATE' &&
      item.matchBy === 'CODE'
    )
  ) {
    return findings.length === 1
      ? '두 약에 같은 성분이 들어 있어요'
      : '중복되는 성분이 확인됐어요'
  }

  if (
    findings.every(item =>
      item.type === 'INGREDIENT_DUPLICATE' &&
      item.matchBy === 'NAME'
    )
  ) {
    return '이름이 같은 성분이 있어요'
  }

  if (
    findings.every(item =>
      item.type === 'EFFICACY_DUPLICATE'
    )
  ) {
    return '같은 효능군에 속하는 약이 있어요'
  }

  if (findings.every(item => item.type === 'OUT_OF_SCOPE')) {
    return '일부 성분은 주의사항을 확인하지 못했어요'
  }

  if (findings.every(item => item.type === 'UNKNOWN_DRUG')) {
    return '약 정보가 부족해 비교하지 못했어요'
  }

  if (
    findings.every(item =>
      item.type === 'OUT_OF_SCOPE' ||
      item.type === 'UNKNOWN_DRUG'
    )
  ) {
    return '일부 약과 성분의 정보를 확인하지 못했어요'
  }

  return fallback
})
// 조회 결과에 따른 상세 설명 및 행동 안내
const resultDescription = computed(() => {
  const findings = highestFindings.value

  // 조회된 주의 정보가 없는 경우
  if (props.highestLevel === 'ok') {
    return '현재 제공되는 정보에서는 해당 조합의 주의사항을 찾지 못했어요. 모든 복용 상황을 확인한 것은 아니므로 복용 전 의사·약사와 상담해 주세요.'
  }

  // 병용금기
  if (findings.some(item => item.type === 'CONTRAINDICATION')) {
    return '함께 복용할 때 문제가 될 수 있는 조합이 확인됐어요. 아래 금기 사유를 확인하고 복용 전 반드시 의사·약사와 상담해 주세요.'
  }

  // 성분 코드 일치
  if (
    findings.some(item =>
      item.type === 'INGREDIENT_DUPLICATE' &&
      item.matchBy === 'CODE'
    )
  ) {
    return '서로 다른 약에 같은 성분이 들어 있어요. 함께 복용하면 해당 성분의 복용량이 늘어날 수 있으므로 의사·약사에게 확인해 주세요.'
  }

  // 효능군 중복
  if (findings.some(item => item.type === 'EFFICACY_DUPLICATE')) {
    return '서로 다른 약이 비슷한 작용을 할 수 있어요. 아래에서 어떤 효능군이 겹치는지 확인하고 의사·약사와 상담해 주세요.'
  }

  // 성분 이름만 일치
  if (
    findings.some(item =>
      item.type === 'INGREDIENT_DUPLICATE' &&
      item.matchBy === 'NAME'
    )
  ) {
    return '이름이 같은 성분이 있지만 성분 코드로 동일한 성분인지 확인하지 못했어요. 복용 전 의사·약사에게 확인해 주세요.'
  }

  // 의약품 정보 부족
  if (findings.some(item => item.type === 'UNKNOWN_DRUG')) {
    return '선택한 약의 정보가 부족해 정확한 비교가 어려워요. 약 이름을 다시 확인하거나 의사·약사에게 문의해 주세요.'
  }

  // 조회 범위 밖의 성분
  if (findings.some(item => item.type === 'OUT_OF_SCOPE')) {
    return '현재 제공되는 정보만으로는 일부 성분의 함께 먹을 때 주의사항을 확인하기 어려워요. 주의사항이 없다는 의미는 아니므로 복용 전 의사·약사와 상담해 주세요.'
  }

  // 그 외 조회 결과
  return '아래 조합별 주의사항을 확인하고 실제 복용 전 의사·약사와 상담해 주세요.'
})

</script>

<template>
  <section class="panel summary result-tone" :class="highestLevel" aria-labelledby="summary-title">
    <!-- 단계별 아이콘 -->
    <div class="summary-icon" aria-hidden="true">
      <AppIcon
        :name="resultIcons[highestLevel] || 'info'"
        :size="32"
        :stroke-width="1.9"
      />
    </div>
     
    <!-- 결과 문구 -->
    <div class="summary-content">
      <div class="summary-meta">
        <span class="summary-badge">
          함께 먹을 때 주의사항
        </span>

        <span class="candidate-name">
          더 먹으려는 약 {{ candidateName }}
        </span>
      </div>

      <h2 id="summary-title">
        {{ resultTitle }}
      </h2>

      <p>
        {{ resultDescription }}
      </p>
    </div>
  </section>
</template>

<style scoped>
/* =========================================
   01. 결과 대문
   ========================================= */

.summary {
  display: flex;
  align-items: flex-start;

  min-width: 0;

  gap: 18px;

  padding: 30px 32px;

  border: none;
  border-radius: var(--radius-hero);

  box-shadow: none;
}


/* =========================================
   02. 상태 아이콘
   ========================================= */

.summary-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  color: inherit;
}


/* =========================================
   03. 결과 정보
   ========================================= */

.summary-content {
  flex: 1;

  min-width: 0;
}

.summary-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;

  gap: 10px;
}

.summary-badge {
  display: inline-flex;
  align-items: center;

  min-height: 30px;

  padding: 4px 10px;

  border-radius: 9px;

  background: rgb(255 255 255 / 72%);

  color: inherit;

  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);

  white-space: nowrap;
}

.candidate-name {
  color: inherit;

  font-size: var(--font-sm);
  font-weight: var(--weight-medium);

  overflow-wrap: anywhere;
}


/* =========================================
   04. 결과 제목 및 설명
   ========================================= */

.summary h2 {
  margin: 12px 0 8px;

  color: inherit;

  font-size: var(--font-3xl);
  font-weight: var(--weight-bold);
  line-height: 1.45;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
  overflow-wrap: anywhere;
}

.summary p {
  margin: 0;

  color: inherit;

  font-size: var(--font-md);
  font-weight: var(--weight-regular);
  line-height: 1.7;

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   05. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .summary {
    gap: 10px;

    padding: 18px;
  }

  .summary-icon {
    width: 24px;
    height: 28px;
  }

  .summary-icon :deep(svg) {
    max-width: 24px;
    max-height: 24px;
  }

  .summary-meta {
    gap: 6px;
  }

  .summary-badge {
    min-height: 28px;

    padding: 4px 8px;

    font-size: 13px;
  }

  .candidate-name {
    font-size: 13px;
  }

  .summary h2 {
    margin: 10px 0 8px;

    font-size: 20px;
  }

  .summary p {
    font-size: 14px;

    line-height: 1.65;
  }
}

@media (max-width: 375px) {
  .summary {
    gap: 8px;

    padding: 16px;
  }

  .summary h2 {
    font-size: 18px;
  }
}
</style>
