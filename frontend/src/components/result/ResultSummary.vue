<script setup>
import { computed } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'
const isMock = import.meta.env.VITE_USE_MOCK === 'true'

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
  dg: '위험 항목이 조회됐어요',
  wn: '주의 항목이 조회됐어요',
  ca: '참고할 항목이 있어요',
  ok: '조회된 주의 항목이 없어요',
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

  if (
    findings.every(item =>
      item.type === 'OUT_OF_SCOPE' ||
      item.type === 'UNKNOWN_DRUG'
    )
  ) {
    return '확인하지 못한 약 정보가 있어요'
  }

  return fallback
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
          {{ isMock ? '테스트 데이터' : '병용 주의사항 조회 결과' }}
        </span>

        <span class="candidate-name">
          비교 약 {{ candidateName }}
        </span>
      </div>

      <h2 id="summary-title">
        {{ resultTitle }}
      </h2>

      <p>
        조회 결과만으로 복용 가능 여부를 판단할 수 없어요.
        의사·약사와 상담해 주세요.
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
