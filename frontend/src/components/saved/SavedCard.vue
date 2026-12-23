<template>
  <!-- 저장된 약은 모두 '먹고 있는 약'이라 약 선택 화면의 '먹고 있는 약' 카드와 같은 모양·색(보라)을 쓴다 -->
  <article class="panel saved-card" :class="{ 'drawer-record': compact }">
    <!-- 제목 줄: 책갈피 표시 · 이름 · 약 개수 · 삭제 -->
    <div class="record-heading">
      <span class="record-mark" aria-hidden="true">
        <AppIcon name="bookmark" :size="compact ? 16 : 18" />
      </span>

      <div class="record-title">
        <component :is="compact ? 'h3' : 'h2'" class="record-name">{{ record.name }}</component>
        <p class="record-date">
          <time :datetime="record.savedAt">{{ dateFormat.format(new Date(record.savedAt)) }}</time> 저장
        </p>
      </div>

      <span class="record-count">약 {{ record.medicines.length }}개</span>

      <button
        class="icon-button delete-button"
        type="button"
        :disabled="loadingId !== null"
        :aria-label="`${record.name} 삭제`"
        :title="`${record.name} 삭제`"
        data-saved-delete
        @click="emit('remove', record.id)"
      >
        <AppIcon name="close" :size="18" aria-hidden="true" />
      </button>
    </div>

    <!-- 약 목록: 약 선택 화면과 같은 줄 모양 (구분선으로만 나눔) -->
    <ul class="medicines">
      <li v-for="medicine in visibleMedicines" :key="medicine.id" class="medicine-item">
        <span class="pill-icon" aria-hidden="true">
          <AppIcon name="pill" :size="compact ? 15 : 17" />
        </span>
        <span class="medicine-copy">
          <span class="medicine-name">{{ medicine.name }}</span>
          <span v-if="medicine.ingredient && !compact" class="medicine-ingredient">{{ medicine.ingredient }}</span>
        </span>
      </li>
    </ul>

    <!-- 하단: 더 보기(왼쪽) · 다시 확인하기(오른쪽) -->
    <div class="saved-actions">
      <button
        v-if="hiddenCount > 0"
        type="button"
        class="expand-button"
        :aria-expanded="expanded"
        @click="expanded = !expanded"
      >
        {{ expanded ? '접기' : `약 ${hiddenCount}개 더 보기` }}
        <AppIcon :name="expanded ? 'chevron-up' : 'chevron-down'" :size="16" aria-hidden="true" />
      </button>

      <button
        class="compare-button"
        type="button"
        :disabled="loadingId !== null"
        :aria-label="`${record.name} 약들로 다시 확인하기`"
        @click="emit('load', record)"
      >
        {{ isLoading ? '불러오는 중…' : '다시 확인하기' }}
        <AppIcon v-if="!isLoading" name="arrow-right" :size="17" aria-hidden="true" />
      </button>
    </div>
  </article>
</template>

<script setup>
import { computed, ref } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'

// 상세 화면과 사이드바에서 저장 기록 한 건을 표시합니다.
// 버튼 클릭은 부모에게 알려 목록 갱신과 화면 이동을 맡깁니다.
const props = defineProps({
  record: { type: Object, required: true },
  loadingId: { type: String, default: null },
  compact: { type: Boolean, default: false },
})

const emit = defineEmits(['load', 'remove'])
const dateFormat = new Intl.DateTimeFormat('ko-KR', {
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
})

// 약 목록 펼침 여부
const expanded = ref(false)

// 기본 표시 개수
const previewCount = 3

// 현재 화면에 표시할 약 목록
const visibleMedicines = computed(() => {
  if (expanded.value) {
    return props.record.medicines
  }

  return props.record.medicines.slice(0, previewCount)
})

// 숨겨진 약 개수
const hiddenCount = computed(() =>
  Math.max(
    props.record.medicines.length - previewCount,
    0,
  ),
)

// 현재 카드 불러오기 진행 여부
const isLoading = computed(() =>
  props.loadingId === props.record.id,
)
</script>

<style scoped>
/* =========================================
   내 약 목록 카드
   - 약 선택 화면 '먹고 있는 약' 카드와 같은 요소를 쓴다
     (작은 보라 표시 · 굵은 제목 · 개수 태그 · 구분선 약 목록)
   - 상자 안에 상자를 넣지 않는다
   ========================================= */
.saved-card {
  --accent: var(--p500);
  --accent-light: var(--p50);
  --accent-text: var(--p700);

  display: flex;
  flex-direction: column;
  width: 100%;
  min-width: 0;
  padding: 22px 24px 16px;
  border: 1px solid var(--border-soft);
  border-radius: var(--radius-card);
  overflow-wrap: anywhere;
  transition: border-color var(--transition-fast), box-shadow var(--transition-fast);
}
@media (hover: hover) and (pointer: fine) {
  .saved-card:hover {
    border-color: var(--p200);
    box-shadow: var(--shadow-card);
  }
}

/* ---------- 제목 줄 ---------- */
.record-heading {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  min-width: 0;
}
/* 약 선택 화면의 숫자 표시(.step)와 같은 크기·모양 */
.record-mark {
  display: inline-grid;
  place-items: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  margin-top: 1px;
  border-radius: 10px;
  background: var(--accent-light);
  color: var(--accent);
}
.record-title {
  flex: 1;
  min-width: 0;
}
.record-name {
  margin: 0;
  color: var(--ink);
  font-size: 19px;
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);
  word-break: keep-all;
  overflow-wrap: anywhere;
}
.record-date {
  margin: 2px 0 0;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.5;
}
/* 약 선택 화면의 개수 태그(.medicine-count)와 같은 모양 */
.record-count {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
  min-height: 28px;
  margin-top: 2px;
  padding: 4px 10px;
  border-radius: var(--radius-sm);
  background: var(--accent-light);
  color: var(--accent-text);
  font-size: 13px;
  font-weight: var(--weight-bold);
  line-height: 1.4;
  white-space: nowrap;
}
/* 삭제: 평소엔 흐리게 */
.delete-button {
  width: 36px;
  height: 36px;
  margin: -2px -10px 0 -6px;
  color: var(--muted);
  opacity: 0.75;
}
.saved-card:hover .delete-button,
.delete-button:focus-visible {
  opacity: 1;
}
@media (hover: hover) and (pointer: fine) {
  .delete-button:not(:disabled):hover {
    background: var(--surface);
    color: var(--ink);
  }
}

/* ---------- 약 목록 (MedList와 같은 줄 모양) ---------- */
.medicines {
  margin: 14px 0 0;
  padding: 0;
  list-style: none;
}
.medicine-item {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  padding: 10px 0;
}
.medicine-item + .medicine-item {
  border-top: 1px solid var(--border-soft);
}
.pill-icon {
  display: inline-grid;
  place-items: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: var(--accent-light);
  color: var(--accent-text);
}
.medicine-copy {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}
.medicine-name {
  color: var(--ink);
  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: 1.45;
  word-break: keep-all;
  overflow-wrap: anywhere;
}
.medicine-ingredient {
  color: var(--secondary);
  font-size: 13px;
  line-height: 1.5;
  word-break: keep-all;
  overflow-wrap: anywhere;
}

/* ---------- 하단 버튼 줄 ---------- */
.saved-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--border-soft);
}
.expand-button,
.compare-button {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  min-height: 40px;
  border: 0;
  border-radius: var(--radius-full);
  font-size: 14px;
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}
.expand-button {
  margin-left: -10px;
  padding: 8px 10px;
  background: transparent;
  color: var(--secondary);
  font-weight: var(--weight-medium);
}
/* 다른 화면의 기본 버튼과 같은 연보라 알약 모양, 크기만 작게 */
.compare-button {
  margin-left: auto;
  padding: 8px 16px;
  background: var(--p100);
  color: var(--p700);
  font-weight: var(--weight-semibold);
}
@media (hover: hover) and (pointer: fine) {
  .expand-button:hover { background: var(--surface); color: var(--ink); }
  .compare-button:not(:disabled):hover { background: var(--p600); color: var(--white); }
}
.expand-button:focus-visible,
.compare-button:focus-visible {
  outline: 3px solid var(--p300);
  outline-offset: 2px;
}
.compare-button:disabled {
  background: var(--surface);
  color: var(--disabled-text);
  cursor: not-allowed;
}

/* ---------- 사이드바용 작은 카드 ---------- */
.drawer-record {
  padding: 16px 16px 12px;
  border-radius: 18px;
  background: var(--surface-light);
}
.drawer-record .record-heading {
  gap: 10px;
}
.drawer-record .record-mark {
  width: 28px;
  height: 28px;
  border-radius: 9px;
}
.drawer-record .record-name {
  font-size: 16px;
}
.drawer-record .record-date {
  font-size: 12px;
}
.drawer-record .record-count {
  min-height: 24px;
  padding: 2px 8px;
  font-size: 12px;
}
.drawer-record .medicines {
  margin-top: 10px;
}
.drawer-record .medicine-item {
  gap: 10px;
  padding: 7px 0;
}
.drawer-record .pill-icon {
  width: 26px;
  height: 26px;
  border-radius: 8px;
}
.drawer-record .medicine-name {
  font-size: 14px;
  font-weight: var(--weight-medium);
}
.drawer-record .saved-actions {
  padding-top: 10px;
}
.drawer-record .compare-button,
.drawer-record .expand-button {
  font-size: 13px;
}

/* ---------- 모바일 ---------- */
@media (max-width: 767px) {
  .saved-card:not(.drawer-record) {
    padding: 18px 18px 14px;
    border-radius: 20px;
  }
  .record-name {
    font-size: 18px;
  }
}
</style>
