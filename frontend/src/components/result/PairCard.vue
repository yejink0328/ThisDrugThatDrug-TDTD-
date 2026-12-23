<script setup>
import { computed } from 'vue'
import LevelTag from '@/components/common/LevelTag.vue'

const props = defineProps({
  pair: { type: Object, required: true },
  candidate: { type: Object, required: true },
})

const findingNames = {
  CONTRAINDICATION: '병용금기',
  INGREDIENT_DUPLICATE: '성분 중복',
  EFFICACY_DUPLICATE: '효능군 중복',
  OUT_OF_SCOPE: '정보 없음',
  UNKNOWN_DRUG: '약 정보 미확인',
}

function labelFor(finding) {
  if (finding.type === 'INGREDIENT_DUPLICATE' && finding.matchBy === 'NAME') return '성분명 일치'
  return findingNames[finding.type] ?? '주의사항'
}

function describe(finding) {
  const {
    type,
    newIngredient,
    withIngredient,
    groupName,
    message,
    reason,
    level,
    matchBy,
    ingredients,
  } = finding

  const label = labelFor(finding)
  const rows = []

  // 조회 범위를 벗어난 성분
  if (type === 'OUT_OF_SCOPE') {
    const names = ingredients?.join(', ')

    if (names) {
      rows.push({
        label: '미확인 성분',
        text: names,
        tone: 'ingredient',
      })
    }

    rows.push({
      label: '조회 범위',
      text: '현재 제공되는 정보만으로는 해당 성분의 함께 먹을 때 주의사항을 확인할 수 없어요.',
      tone: 'scope',
      level,
    })

    rows.push({
      label: '확인 방법',
      text: '약 봉투나 제품에 표시된 성분명과 지금 먹고 있는 약을 의사·약사에게 알려 주세요.',
      tone: 'scope',
      level,
    })

    return rows
  }

  // 의약품 정보 부족
  if (type === 'UNKNOWN_DRUG') {
    return [
      {
        label: '약 정보 미확인',
        text: '선택한 약의 정보를 찾지 못해 함께 먹을 때 주의사항을 확인하지 못했어요.',
        tone: 'scope',
        level,
      },
      {
        label: '확인 방법',
        text: '약 봉투에 적힌 정확한 제품명을 확인하고 다시 검색해 주세요.',
        tone: 'scope',
        level,
      },
    ]
  }

  // 병용금기
  if (type === 'CONTRAINDICATION') {
    if (newIngredient && withIngredient) {
      rows.push({
        label,
        text: `${withIngredient} ＋ ${newIngredient}`,
        tone: 'ingredient',
      })
    }

    rows.push({
      label: reason?.trim() ? '금기 사유' : '주의사항',
      text: reason?.trim() || message,
      tone: 'alert',
      level,
    })

    return rows
  }

  // 성분 중복 및 성분명 일치
  if (type === 'INGREDIENT_DUPLICATE') {
    if (newIngredient) {
      rows.push({
        label,
        text: newIngredient,
        tone: 'ingredient',
      })
    }

    rows.push({
      label: '주의사항',
      text: matchBy === 'NAME'
        ? '두 약의 성분 이름이 같지만 성분 코드로 동일한 성분인지 확인하지 못했어요. 정확한 성분 확인이 필요해요.'
        : message,
      tone: 'alert',
      level,
    })

    return rows
  }

  // 효능군 중복
  if (type === 'EFFICACY_DUPLICATE') {
    if (groupName) {
      rows.push({
        label,
        text: groupName,
        tone: 'ingredient',
      })
    }

    rows.push({
      label: '주의사항',
      text: message,
      tone: 'alert',
      level,
    })

    return rows
  }

  // 그 외 서버에서 전달된 주의사항
  return [
    {
      label,
      text: message,
      tone: 'alert',
      level,
    },
  ]
}

const details = computed(() => {
  const { findings, level, message } = props.pair

  if (findings?.length) {
    return findings.flatMap(describe)
  }

  if (level === 'ok') {
    return [
      {
        label: '조회 결과',
        text: '현재 확인한 정보에서는 두 약 사이의 병용금기, 성분 중복 또는 효능군 중복이 조회되지 않았어요.',
        tone: 'scope',
      },
      {
        label: '조회 범위',
        text: '모든 약물 상호작용과 개인별 건강 상태를 확인한 결과는 아니에요.',
        tone: 'scope',
      },
    ]
  }

  return [
    {
      label: '주의사항',
      text: message || '제공된 정보만으로는 주의사항을 확인하기 어려워요.',
      tone: 'alert',
      level,
    },
  ]
})

const drugs = computed(() => [
  { role: '먹고 있는 약', drug: props.pair.medicine },
  { role: '더 먹으려는 약', drug: props.candidate },
])
</script>

<template>
  <article class="pair" :class="pair.level">
    <div class="pair-top">
      <LevelTag :level="pair.level" />
      <h3>{{ pair.medicine.name }} <span class="plus">＋</span> {{ candidate.name }}</h3>
    </div>
    <!-- 핵심 주의사항 -->
    <dl class="pair-details">
      <div v-for="(row, index) in details" :key="index" class="detail-row" :class="[row.tone, row.level]">
        <dt>{{ row.label }}</dt>
        <dd>{{ row.text }}</dd>
      </div>
    </dl>

    <details class="evidence">
      <summary>약별 성분과 조회 근거</summary>
      <div class="evidence-content">
        <div class="drug-list">
          <div
            v-for="{ role, drug } in drugs"
            :key="role"
            class="drug"
          >
        <span class="drug-role">{{ role }}</span>
        <strong>{{ drug.name }}</strong>
        <p>{{ drug.ingredient || '등록된 성분 정보가 없어요.' }}</p>
        </div>
      </div>

      <!-- 상세 조회 근거 -->
      <section v-for="(item, index) in pair.findings" :key="index" class="finding">
        <h4>
          <LevelTag :level="item.level || pair.level" />
          {{ labelFor(item) }}
        </h4>
        <p v-if="item.matchBy === 'CODE'">성분 코드가 일치해요.</p>
        <p v-else-if="item.matchBy === 'NAME'">성분명만 일치해요. 같은 성분인지 확인이 필요해요.</p>
        <p v-if="item.withIngredient">
          <strong>먹고 있는 약 성분</strong>
          {{ item.withIngredient }}
        </p>
        <p v-if="item.newIngredient">
          <strong>더 먹으려는 약 성분</strong>
          {{ item.newIngredient }}
        </p>
        <p v-if="item.groupName">
          <strong>공통 효능군</strong>
          {{ item.groupName }}
        </p>
        <p v-if="item.ingredients?.length">
          <strong>미확인 성분</strong>
          {{ item.ingredients.join(', ') }}</p>
        <p v-if="item.reason">
          <strong>금기 사유</strong>
          {{ item.reason }}
        </p>
        <p v-if="item.message && (!item.reason || !item.message.includes(item.reason))"
            class="finding-message">
          {{ item.message }}
        </p>
      </section>

      <!-- 상세 근거가 없는 경우 -->
      <p v-if="!pair.findings?.length && pair.message" class="finding">
        {{ pair.message }}
      </p>
      </div>
    </details>
  </article>
</template>

<style scoped>
/* =========================================
   01. 개별 약 조합
   ========================================= */

.pair {
  min-width: 0;

  padding-top: 22px;

  border-top: 1px solid var(--border-soft);

  overflow-wrap: anywhere;
}

.pair + .pair {
  margin-top: 22px;
}


/* =========================================
   02. 위험 단계 및 약 조합명
   ========================================= */

.pair-top {
  display: flex;
  align-items: flex-start;

  gap: 12px;

  min-width: 0;
}

.pair-top h3 {
  flex: 1;

  min-width: 0;

  margin: 0;

  color: var(--ink);

  font-size: 19px;
  font-weight: var(--weight-bold);
  line-height: 1.55;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
  overflow-wrap: anywhere;
}

.plus {
  margin-inline: 3px;

  color: var(--secondary);

  font-weight: var(--weight-medium);
}


/* =========================================
   03. 상세 주의사항 공통
   ========================================= */

.pair-details {
  display: grid;

  gap: 14px;

  min-width: 0;

  margin: 18px 0 0;
}

.detail-row {
  display: grid;

  grid-template-columns: 100px minmax(0, 1fr);

  align-items: baseline;

  gap: 10px;

  padding: 0 12px;

  line-height: 1.65;
}

.detail-row dt {
  font-size: var(--font-md);
  font-weight: var(--weight-bold);

  word-break: keep-all;
}

.detail-row dd {
  min-width: 0;

  margin: 0;

  color: var(--body);

  font-size: var(--font-md);
  font-weight: var(--weight-medium);

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   04. 성분 중복 및 효능군
   ========================================= */

.ingredient {
  color: var(--p700);
}

.ingredient dd {
  color: inherit;

  font-weight: var(--weight-semibold);
}


/* =========================================
   05. 주의사항 및 금기 사유
   ========================================= */

.alert {
  padding: 14px 12px;

  border-radius: 14px;

  background: var(--light);

  color: var(--text);
}

.alert dt {
  font-size: 17px;
  font-weight: var(--weight-bold);
}

.alert dd {
  color: inherit;

  font-size: 17px;
  font-weight: var(--weight-semibold);
}


/* =========================================
   06. 조회 범위
   ========================================= */

.scope {
  color: var(--scope-text, #176274);
}

.scope dd {
  color: var(--body);

  font-weight: var(--weight-medium);
}


/* =========================================
   07. 상세정보 펼치기
   ========================================= */

.evidence {
  min-width: 0;

  margin-top: 14px;

  border-radius: 14px;

  color: var(--body);
}

.evidence[open] {
  background: #f6f8fc;
}

.evidence summary {
  min-height: 44px;

  padding: 10px 14px;

  border-radius: 12px;

  color: var(--p700);

  font-size: 15px;
  font-weight: var(--weight-semibold);
  line-height: 1.6;

  cursor: pointer;

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast);
}

.evidence summary::marker {
  font-size: 12px;
}

@media (hover: hover) and (pointer: fine) {
  .evidence summary:hover {
    background: var(--p600);
    color: var(--white);
  }
}

.evidence-content {
  min-width: 0;

  padding: 6px 16px 18px;
}


/* =========================================
   08. 약별 성분 정보
   ========================================= */

.drug-list {
  display: grid;

  gap: 10px;
}

.drug {
  display: grid;

  min-width: 0;

  gap: 5px;

  padding: 14px;

  border: 1px solid var(--border-soft);
  border-radius: 12px;

  background: var(--white);
}

.drug-role {
  justify-self: start;

  padding: 3px 8px;

  border-radius: 7px;

  background: var(--p50);

  color: var(--p700);

  font-size: 12px;
  font-weight: var(--weight-semibold);
}

.drug:nth-child(2) .drug-role {
  background: var(--mint-light);

  color: var(--mint-text);
}

.drug strong {
  color: var(--ink);

  font-size: 15px;
  font-weight: var(--weight-semibold);
  line-height: 1.6;
}

.drug p {
  margin: 0;

  color: var(--secondary);

  font-size: 14px;
  line-height: 1.65;
}


/* =========================================
   09. 상세 조회 근거
   ========================================= */

.finding {
  min-width: 0;

  margin: 16px 0 0;
  padding-top: 16px;

  border-top: 1px solid var(--border-soft);

  color: var(--body);

  font-size: 14px;
  line-height: 1.7;

  word-break: keep-all;
  overflow-wrap: anywhere;
}

.finding h4 {
  display: flex;
  align-items: center;
  flex-wrap: wrap;

  gap: 8px;

  margin: 0 0 10px;

  color: var(--ink);

  font-size: 16px;
  font-weight: var(--weight-semibold);
}

.finding p {
  margin: 5px 0 0;
}

.finding strong {
  margin-right: 6px;

  color: var(--ink);

  font-weight: var(--weight-semibold);
}

.finding .finding-message {
  margin-top: 10px;

  color: var(--secondary);
}


/* =========================================
   10. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .pair {
    padding-top: 18px;
  }

  .pair + .pair {
    margin-top: 16px;
  }

  .pair-top {
    flex-direction: column;
    align-items: flex-start;

    gap: 9px;
  }

  .pair-top h3 {
    width: 100%;

    font-size: 17px;
  }

  .pair-details {
    gap: 13px;

    margin-top: 13px;
  }

  .detail-row {
    grid-template-columns: minmax(0, 1fr);

    gap: 4px;

    padding: 0;
  }

  .detail-row dt {
    font-size: 15px;
  }

  .detail-row dd {
    font-size: 15px;
  }

  .alert {
    padding: 12px;

    border-radius: 13px;
  }

  .alert dt,
  .alert dd {
    font-size: 16px;
  }

  .evidence {
    margin-top: 12px;
  }

  .evidence summary {
    padding: 10px 12px;

    font-size: 15px;
  }

  .evidence-content {
    padding: 4px 12px 14px;
  }

  .drug {
    padding: 12px;
  }

  .finding {
    font-size: 14px;
  }
}


/* =========================================
   11. 작은 모바일 화면
   ========================================= */

@media (max-width: 375px) {
  .pair-top h3 {
    font-size: 16px;
  }

  .detail-row dt,
  .detail-row dd {
    font-size: 14px;
  }

  .alert dt,
  .alert dd {
    font-size: 15px;
  }

  .evidence summary {
    font-size: 14px;
  }
}
</style>