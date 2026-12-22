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

<template>
  <article class="panel saved-card" :class="{ 'drawer-record': compact }">
    <!-- 우측 상단 삭제 버튼 -->
    <button
      class="icon-button delete-button"
      type="button"
      :disabled="loadingId !== null"
      :aria-label="`${record.name} 삭제`"
      :title="`${record.name} 삭제`"
      data-saved-delete
      @click="emit('remove', record.id)"
    >
      <AppIcon
        name="close"
        :size="19"
        aria-hidden="true"
      />
    </button>
    <!-- 저장 조합 제목 -->
    <div class="record-heading">
      <span class="record-icon" aria-hidden="true">
        <AppIcon name="bookmark" :size="24" />
      </span>

      <div class="record-info">
        <component
          :is="compact ? 'h3' : 'h2'"
          class="record-name"
        >{{ record.name }}</component>
        <p class="record-date">
          <time :datetime="record.savedAt">{{ dateFormat.format(new Date(record.savedAt)) }}</time>
          저장
        </p>
        </div>

        <span class="record-count">약 {{ record.medicines.length }}개</span>
      </div>  
    <!-- 저장한 약 목록 -->
    <ul class="medicines">
      <li v-for="medicine in visibleMedicines" :key="medicine.id" class="medicine-item">
          <span class="pill-icon" aria-hidden="true">
            <AppIcon name="pill" :size="21" />
          </span>
          <div class="medicine-info">
            <p class="medicine-name">{{ medicine.name }}</p>
            <p
            v-if="medicine.ingredient && !compact"
            class="medicine-ingredient"
            >   
            {{ medicine.ingredient }}
            </p>
        </div>
      </li>
    </ul>
    <!-- 3개 초과 시 전체 보기 -->
    <button
      v-if="hiddenCount > 0"
      type="button"
      class="expand-button"
      :aria-expanded="expanded"
      @click="expanded = !expanded"
    >
      <span>
        {{ expanded ? '접기' : `약 ${hiddenCount}개 더 보기` }}
      </span>

      <AppIcon
        :name="expanded ? 'chevron-up' : 'chevron-down'"
        :size="17"
        aria-hidden="true"
      />
    </button>

    <!-- 다시 비교하기 -->
    <div class="saved-actions">
      <button
        class="button compare-button"
        type="button"
        :disabled="loadingId !== null"
        :aria-label="`${record.name} 약들로 다시 비교하기`"
        @click="emit('load', record)"
      >
      <span>
        {{ isLoading ? '불러오는 중…' : '이 약들로 다시 비교하기' }}
      </span>
      <AppIcon
          v-if="!isLoading"
          name="arrow-right"
          :size="19"
          aria-hidden="true"
        />
      </button>
    </div>
  </article>
</template>

<style scoped>
/* =========================================
   01. 저장 카드
   ========================================= */

.saved-card {
  position: relative;

  display: flex;
  flex-direction: column;

  width: 100%;
  min-width: 0;

  padding: 24px;

  border-radius: var(--radius-card);

  overflow-wrap: anywhere;
}


/* =========================================
   02. 우측 상단 삭제 버튼
   ========================================= */

.delete-button {
  position: absolute;
  top: 6px;
  right: 6px;

  z-index: 1;
}


/* =========================================
   03. 저장 조합 제목 영역
   ========================================= */

.record-heading {
  display: flex;
  align-items: center;

  min-width: 0;

  gap: 12px;

  padding-right: 30px;
}

.record-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 48px;
  height: 48px;

  border-radius: 15px;

  background: var(--p50);

  color: var(--p700);
}

.saved-card:nth-of-type(even) .record-icon {
  background: var(--mint-light);

  color: var(--mint-text);
}

.record-info {
  flex: 1;

  min-width: 0;
}

.record-name {
  margin: 0;

  color: var(--ink);

  font-size: 20px;
  font-weight: var(--weight-bold);
  line-height: 1.45;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
  overflow-wrap: anywhere;
}

.record-date {
  margin: 4px 0 0;

  color: var(--secondary);

  font-size: 14px;
  font-weight: var(--weight-regular);
  line-height: 1.5;
}

.record-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  min-height: 30px;

  padding: 5px 10px;

  border-radius: var(--radius-full);

  background: var(--p50);

  color: var(--p700);

  font-size: 14px;
  font-weight: var(--weight-semibold);

  white-space: nowrap;
}


/* =========================================
   04. 약 목록
   ========================================= */

.medicines {
  display: grid;

  gap: 10px;

  margin: 20px 0 0;
  padding: 0;

  list-style: none;
}

.medicine-item {
  display: flex;
  align-items: center;

  min-width: 0;

  gap: 12px;

  padding: 12px;

  border: 1px solid var(--border-soft);
  border-radius: 15px;

  background: #f8f9ff;
}


/* =========================================
   05. 약 아이콘
   ========================================= */

.pill-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 38px;
  height: 38px;

  border-radius: 12px;

  background: var(--p50);

  color: var(--p700);
}

.medicine-item:nth-child(even) .pill-icon {
  background: var(--mint-light);

  color: var(--mint-text);
}


/* =========================================
   06. 약 이름 및 성분
   ========================================= */

.medicine-info {
  flex: 1;

  min-width: 0;
}

.medicine-name {
  margin: 0;

  color: var(--ink);

  font-size: 16px;
  font-weight: var(--weight-semibold);
  line-height: 1.5;

  word-break: keep-all;
  overflow-wrap: anywhere;
}

.medicine-ingredient {
  margin: 3px 0 0;

  color: var(--secondary);

  font-size: 14px;
  font-weight: var(--weight-regular);
  line-height: 1.5;

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   07. 약 더보기
   ========================================= */

.expand-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  align-self: center;

  min-height: 44px;

  gap: 6px;

  margin-top: 8px;
  padding: 8px 16px;

  border: none;
  border-radius: var(--radius-full);

  background: transparent;

  color: var(--p700);

  font-size: 14px;
  font-weight: var(--weight-medium);

  cursor: pointer;

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast);
}

.expand-button:hover,
.expand-button:focus-visible {
  background: var(--p600);

  color: var(--white);
}


/* =========================================
   08. 다시 비교하기 버튼
   ========================================= */

.saved-actions {
  margin-top: auto;
  padding-top: 22px;
}

.saved-actions::before {
  display: block;

  width: 100%;
  height: 1px;

  margin-bottom: 18px;

  background: var(--border-soft);

  content: '';
}

.compare-button {
  display: flex;
  align-items: center;
  justify-content: center;

  width: 100%;
  min-height: 48px;

  gap: 10px;

  padding: 12px 18px;

  border-radius: var(--radius-full);

  font-size: 16px;
  font-weight: var(--weight-semibold);
}


/* =========================================
   09. 사이드바용 간소화 카드
   ========================================= */

.drawer-record {
  padding: 16px;

  border-radius: 18px;
}

.drawer-record .record-heading {
  gap: 8px;

  padding-right: 34px;
}

.drawer-record .record-icon {
  width: 38px;
  height: 38px;

  border-radius: 12px;
}

.drawer-record .record-name {
  font-size: 16px;
}

.drawer-record .record-date {
  font-size: 12px;
}

.drawer-record .record-count {
  padding: 4px 7px;

  font-size: 12px;
}

.drawer-record .medicines {
  gap: 6px;

  margin-top: 14px;
}

.drawer-record .medicine-item {
  gap: 8px;

  padding: 8px 10px;
}

.drawer-record .pill-icon {
  width: 30px;
  height: 30px;

  border-radius: 10px;
}

.drawer-record .medicine-name {
  font-size: 14px;
}

.drawer-record .compare-button {
  min-height: 44px;

  font-size: 14px;
}


/* =========================================
   10. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .saved-card:not(.drawer-record) {
    padding: 20px;

    border-radius: 20px;
  }

  .record-heading {
    gap: 10px;

    padding-right: 30px;
  }

  .record-icon {
    width: 44px;
    height: 44px;

    border-radius: 14px;
  }

  .record-name {
    font-size: 18px;
  }

  .record-date {
    font-size: 13px;
  }

  .record-count {
    min-height: 28px;

    padding: 4px 8px;

    font-size: 13px;
  }

  .medicines {
    margin-top: 18px;
  }

  .medicine-item {
    gap: 10px;

    padding: 10px;
  }

  .pill-icon {
    width: 36px;
    height: 36px;
  }

  .medicine-name {
    font-size: 16px;
  }

  .medicine-ingredient {
    font-size: 13px;
  }

  .saved-actions {
    padding-top: 20px;
  }

  .compare-button {
    min-height: 44px;

    font-size: 15px;
  }
}


/* =========================================
   11. 작은 모바일
   ========================================= */

@media (max-width: 375px) {
  .saved-card:not(.drawer-record) {
    padding: 16px;
  }

  .record-heading {
    gap: 8px;

    padding-right: 34px;
  }

  .record-icon {
    width: 36px;
    height: 36px;
  }

  .record-name {
    font-size: 16px;
  }

  .record-date {
    font-size: 12px;
  }

  .record-count {
    padding: 4px 7px;

    font-size: 12px;
  }

  .medicine-name {
    font-size: 15px;
  }

  .compare-button {
    padding-inline: 10px;

    font-size: 14px;
  }
}
</style>