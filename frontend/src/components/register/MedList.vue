<template>
  <ul ref="listEl" class="meds" :aria-label="label">
    <!-- 등록된 약 목록 -->
    <li v-for="(drug, index) in meds" :key="drug.id" class="med">
      <!-- 알약 아이콘 -->
      <span class="medicine-icon" aria-hidden="true">
        <AppIcon name="pill" :size="23" />
      </span>
      <!-- 약 이름 및 성분 -->
      <div class="med-copy">
        <div class="med-name">{{ drug.name }}</div>
        <div v-if="drug.ingredient || drug.company" class="medicine-caption">
          {{ drug.ingredient || drug.company }}
        </div>
      </div>

      <!-- 약 삭제 버튼 -->
      <button
        v-if="removable"
        class="icon-button remove"
        type="button"
        :aria-label="`${drug.name} 삭제`"
        :title="`${drug.name} 삭제`"
        @click="onRemove(drug, index)"
      >
        <AppIcon name="close" :size="20" aria-hidden="true"/>
      </button>
    </li>
    <!-- 약이 하나도 없을 때 -->
    <li v-if="!meds.length && emptyText" class="empty-state">
      <span class="empty-icon" aria-hidden="true">
        <AppIcon name="pill" :size="26" />
      </span>
      <p class="empty-description">
      {{ emptyText }}
      </p>
    </li>
  </ul>
</template>



<script setup>
import { nextTick, ref } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'

defineProps({
    meds: { type: Array, required: true }, // { id, name, ingredient } 객체 배열
    label: { type: String, required: true }, // 스크린리더가 읽는 목록 설명
    removable: { type: Boolean, default: true }, // false면 삭제 버튼을 숨김
    emptyText: { type: String, default: '' }, // 목록이 비었을 때 보여줄 문구
})

const emit = defineEmits(['remove', 'emptied'])

const listEl = ref(null)

async function onRemove(drug, index) {
  emit('remove', drug.id)

  // 부모가 목록을 바꾼 뒤 화면이 갱신되면, 다음 삭제 버튼으로 포커스를 옮깁니다.
  await nextTick()
  const buttons = listEl.value?.querySelectorAll('button') ?? []

  if (buttons.length) {
    buttons[Math.min(index, buttons.length - 1)].focus()
  } else {
    emit('emptied')
  }
}
</script>

<style scoped>
/* =========================================
   01. 약 목록 전체 영역
   ========================================= */

.meds {
  display: flex;
  flex-direction: column;

  width: 100%;
  min-width: 0;

  margin: 10px 0 0;
  padding: 0;

  list-style: none;
}


/* =========================================
   02. 등록된 약 개별 항목
   ========================================= */

.med {
  display: flex;
  align-items: center;

  width: 100%;
  min-width: 0;
  min-height: 80px;

  gap: 14px;

  padding: 14px 0;

  background: transparent;
}

/* 약 사이 구분선 */

.med + .med {
  border-top: 1px solid var(--border-soft);
}


/* =========================================
   03. 알약 아이콘
   ========================================= */

.medicine-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 44px;
  height: 44px;

  border-radius: 14px;

  background: var(--accent-light);

  color: var(--accent-text);
}


/* =========================================
   04. 약 정보 영역
   ========================================= */

.med-copy {
  display: flex;
  flex-direction: column;

  flex: 1;

  min-width: 0;

  gap: 4px;
}


/* =========================================
   05. 약 이름
   ========================================= */

.med-name {
  color: var(--ink);

  font-size: var(--font-lg);
  font-weight: var(--weight-semibold);
  line-height: 1.5;
  letter-spacing: var(--spacing-body);

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   06. 성분명 및 제조사
   ========================================= */

.medicine-caption {
  color: var(--secondary);

  font-size: var(--font-sm);
  font-weight: var(--weight-regular);
  line-height: 1.5;
  letter-spacing: var(--spacing-caption);

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   07. 삭제 버튼
   ========================================= */

.remove {
  flex-shrink: 0;

  margin-left: auto;
  margin-right: -6px;
}


/* =========================================
   08. 약이 없는 상태
   ========================================= */

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  width: 100%;
  min-height: 148px;

  gap: 12px;

  padding: 24px 12px;

  text-align: center;
}


/* =========================================
   09. 빈 상태 알약 아이콘
   ========================================= */

.empty-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 52px;
  height: 52px;

  border-radius: 18px;

  background: var(--accent-light);

  color: var(--accent-text);
}


/* =========================================
   10. 빈 상태 안내 문구
   ========================================= */

.empty-description {
  margin: 0;

  color: var(--secondary);

  font-size: var(--font-md);
  font-weight: var(--weight-regular);
  line-height: 1.6;
  letter-spacing: var(--spacing-body);

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   11. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .meds {
    margin-top: 6px;
  }

  .med {
    min-height: 72px;

    gap: 10px;

    padding: 12px 0;
  }

  .medicine-icon {
    width: 38px;
    height: 38px;

    border-radius: 12px;
  }

  .med-copy {
    gap: 3px;
  }

  .med-name {
    font-size: 16px;
  }

  .medicine-caption {
    font-size: 13px;
  }

  .empty-state {
    min-height: 116px;

    gap: 10px;

    padding: 18px 8px;
  }

  .empty-icon {
    width: 44px;
    height: 44px;

    border-radius: 14px;
  }

  .empty-description {
    font-size: 14px;
  }
}


/* =========================================
   12. 작은 모바일 화면
   ========================================= */

@media (max-width: 375px) {
  .med {
    gap: 8px;
  }

  .medicine-icon {
    width: 34px;
    height: 34px;

    border-radius: 11px;
  }

  .med-name {
    font-size: 15px;
  }

  .medicine-caption {
    font-size: 12px;
  }

  .empty-description {
    font-size: 13px;
  }
}
</style>