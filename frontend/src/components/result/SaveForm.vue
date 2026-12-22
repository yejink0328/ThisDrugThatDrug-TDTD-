<script setup>
import { ref } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'

defineProps({
  medicines: { type: Array, required: true },
  saving: { type: Boolean, default: false },
  candidateName: {type: String, default: '',},
})

// 입력과 포커스는 폼에서 관리하고, 저장할 이름을 이벤트로 부모에게 전달합니다.
const emit = defineEmits(['save'])
const name = ref('')
const submitButton = ref(null)

// 저장 요청을 부모 컴포넌트에 전달
function submit() {
    emit('save', name.value)
    submitButton.value?.focus()
}
    // 신규 저장에 성공했을 때만 입력값을 초기화합니다.
  function resetName() {
    name.value = ''
  }
defineExpose({
  resetName,
})
</script>

<template>
  <form class="panel save-panel" aria-labelledby="save-title" @submit.prevent="submit">
    <!-- 저장 카드 제목 -->
    <div class="save-heading">
      <span class="bookmark-icon" aria-hidden="true">
        <AppIcon name="bookmark" :size="25" />
      </span>
    <h2 id="save-title">현재 복용약 저장</h2>
    <span class="medicine-count">
        {{ medicines.length }}개
      </span>
    </div>
    <!-- 저장할 약 목록 -->
    <ul class="save-medicines">
      <li v-for="medicine in medicines" :key="medicine.id" class="save-medicine">
        <span class="pill-icon" aria-hidden="true">
          <AppIcon name="pill" :size="21" />
        </span>
        <span class="medicine-name">{{ medicine.name }}</span>
      </li>
    </ul>

    <!-- 저장 제외 안내 -->
        <div class="exclude-notice">
      <AppIcon
        name="info"
        :size="17"
        aria-hidden="true"
      />

      <p v-if="candidateName">
        저장 목록에서 제외 · {{ candidateName }}
      </p>

      <p v-else>
        비교 약은 저장 목록에 포함되지 않아요.
      </p>
    </div>

    <div class="name-option">
      <label for="saved-name">
        저장 이름
        <span>(선택)</span></label>
        <input
          id="saved-name"
          v-model="name"
          type="text"
          maxlength="20"
          autocomplete="off"
          placeholder="예: 아침 복용약"
          :readonly="saving"
        />
    </div>
    <!-- 저장 및 내역 보기 -->
    <div class="save-controls">
      <RouterLink class="history-link" :to="{ name: 'history' }">
        저장 내역 보기
        <AppIcon
          name="arrow-right"
          :size="17"
          aria-hidden="true"
        />
      </RouterLink>
      <button ref="submitButton" class="button save-button" type="submit" :disabled="saving || !medicines.length">
        <AppIcon
          name="bookmark"
          :size="18"
          aria-hidden="true"
        />
        {{ saving ? '저장 중…' : '저장하기' }}
      </button>
    </div>
  </form>
</template>

<style scoped>
/* =========================================
   01. 저장 카드
   ========================================= */

.save-panel {
  width: 100%;
  min-width: 0;

  padding: 26px;

  border-radius: var(--radius-card);

  overflow-wrap: anywhere;
}


/* =========================================
   02. 카드 제목
   ========================================= */

.save-heading {
  display: flex;
  align-items: center;

  gap: 10px;

  min-width: 0;
}

.save-heading h2 {
  flex: 1;

  min-width: 0;

  margin: 0;

  color: var(--ink);

  font-size: 20px;
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
}

.bookmark-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 44px;
  height: 44px;

  border-radius: 15px;

  background: var(--p50);

  color: var(--p700);
}

.medicine-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  min-height: 28px;

  padding: 4px 9px;

  border-radius: var(--radius-full);

  background: var(--p50);

  color: var(--p700);

  font-size: 14px;
  font-weight: var(--weight-semibold);

  white-space: nowrap;
}


/* =========================================
   03. 저장할 약 목록
   ========================================= */

.save-medicines {
  display: grid;

  gap: 10px;

  margin: 20px 0 0;
  padding: 0;

  list-style: none;
}

.save-medicine {
  display: flex;
  align-items: center;

  min-width: 0;

  gap: 10px;

  padding: 10px 12px;

  border: 1px solid var(--border-soft);
  border-radius: 14px;

  background: #f8f9ff;
}

.pill-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 36px;
  height: 36px;

  border-radius: 12px;

  background: var(--p50);

  color: var(--p700);
}

.save-medicine:nth-child(even) .pill-icon {
  background: var(--mint-light);

  color: var(--mint-text);
}

.medicine-name {
  min-width: 0;

  color: var(--ink);

  font-size: 16px;
  font-weight: var(--weight-semibold);
  line-height: 1.5;

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   04. 비교 약 제외 안내
   ========================================= */

.exclude-notice {
  display: flex;
  align-items: flex-start;

  gap: 7px;

  margin-top: 16px;

  color: var(--secondary);

  font-size: 14px;
  line-height: 1.6;
}

.exclude-notice > :first-child {
  flex-shrink: 0;

  margin-top: 3px;
}

.exclude-notice p {
  min-width: 0;

  margin: 0;

  overflow-wrap: anywhere;
}


/* =========================================
   05. 저장 이름
   ========================================= */

.name-option {
  margin-top: 22px;
  padding-top: 22px;

  border-top: 1px solid var(--border-soft);
}

.name-option label {
  display: flex;
  align-items: baseline;

  gap: 5px;

  margin-bottom: 10px;

  color: var(--ink);

  font-size: var(--font-md);
  font-weight: var(--weight-medium);
}

.name-option label span {
  color: var(--secondary);

  font-size: var(--font-sm);
  font-weight: var(--weight-regular);
}

.name-option input[type='text'] {
  width: 100%;
  min-height: 50px;

  padding: 12px 16px;

  border-radius: 14px;

  font-size: 16px;
}


/* =========================================
   06. 하단 버튼 영역
   ========================================= */

.save-controls {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;

  gap: 10px;

  margin-top: 20px;
}

.history-link {
  display: inline-flex;
  align-items: center;

  min-height: 44px;

  gap: 6px;

  color: var(--secondary);

  font-size: 14px;
  font-weight: var(--weight-medium);

  text-decoration: none;

  white-space: nowrap;

  transition: color var(--transition-fast);
}

.history-link:hover {
  color: var(--p700);
}

.save-button {
  min-height: 46px;

  padding: 10px 20px;

  gap: 7px;

  white-space: nowrap;
}


/* =========================================
   07. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .save-panel {
    padding: 20px;

    border-radius: 20px;
  }

  .save-heading h2 {
    font-size: 19px;
  }

  .save-medicines {
    margin-top: 16px;
  }

  .exclude-notice {
    font-size: 13px;
  }

  .name-option {
    margin-top: 20px;
    padding-top: 20px;
  }

  .save-controls {
    margin-top: 16px;
  }

  .save-button {
    min-height: 44px;

    padding: 10px 18px;
  }
}

@media (max-width: 375px) {
  .save-panel {
    padding: 16px;
  }

  .save-heading {
    gap: 8px;
  }

  .save-heading h2 {
    font-size: 17px;
  }

  .bookmark-icon {
    width: 38px;
    height: 38px;
  }

  .medicine-count {
    font-size: 13px;
  }

  .history-link {
    font-size: 13px;
  }

  .save-button {
    padding: 10px 14px;

    font-size: 14px;
  }
}
</style>
