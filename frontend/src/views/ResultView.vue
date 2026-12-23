<script setup>
import { ref, watch } from 'vue'
import { checkCombination } from '@/api/drugApi'
import AppIcon from '@/components/common/AppIcon.vue'
import ResultSummary from '@/components/result/ResultSummary.vue'
import PairCard from '@/components/result/PairCard.vue'
import AiChatCard from '@/components/result/AiChatCard.vue'
import SymptomNotice from '@/components/result/SymptomNotice.vue'
import SaveForm from '@/components/result/SaveForm.vue'
import { useSavedStore } from '@/stores/useSavedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useMedStore } from '@/stores/useMedStore'
import { useAuthStore } from '@/stores/useAuthStore'
const med = useMedStore()
const result = ref(null)
const loading = ref(false)
const failed = ref(false)
const retry = ref(0)

// 약 조합을 검사해서 나온 값을 저장. 
// result에는 highestLevel과 pairs[medicine, level, message]가 저장.


watch(
  [() => [...med.currentMeds], () => med.candidate, retry],
  async ([currentMeds, candidate], _previous, onCleanup) => {
    let active = true
    onCleanup(() => { active = false })
    result.value = null
    failed.value = false
    loading.value = false
    if (!currentMeds.length || !candidate) return
    loading.value = true
    try {
      const response = await checkCombination(currentMeds, candidate)
      if (active) result.value = response
    } catch (error) {
      console.error('병용 판정 실패:', error)
      if (active) failed.value = true
    } finally {
      if (active) loading.value = false
    }
  },
  { immediate: true },
)

// 복용약 저장
const saved = useSavedStore()
const toast = useToastStore()
const auth = useAuthStore()
const saving = ref(false)
const saveForm = ref(null)

async function save(name) {
  if (!auth.isLoggedIn) {
    toast.show('로그인 후 저장할 수 있어요.')
    return
  }

  if (saving.value) return
  if (!result.value?.pairs.length || !med.candidate) return

  saving.value = true

  try {
    const status = await saved.addRecord(med.currentMeds, name)

    switch (status) {
      case 'added':
        toast.show('현재 복용약을 저장했어요.')
        saveForm.value?.resetName()
        break

      case 'alreadySaved':
        toast.show('이미 저장한 약 조합이에요.')
        break

      case 'duplicateName':
        toast.show('이미 사용 중인 조합 이름이에요.')
        break

      case 'duplicateComposition':
        toast.show('같은 약으로 구성된 조합이 이미 있어요.')
        break

      case 'duplicate':
        toast.show('같은 이름 또는 구성의 조합이 이미 있어요.')
        break

      case 'unauthorized':
        toast.show('로그인이 만료됐어요. 다시 로그인해 주세요.')
        break

      case 'empty':
        toast.show('저장할 복용약을 먼저 등록해 주세요.')
        break

      case 'cancelled':
        break

      default:
        toast.show('저장 결과를 확인하지 못했어요.')
    }
  } catch {
    toast.show('저장하지 못했어요. 다시 시도해 주세요.')
  } finally {
    saving.value = false
  }
}
</script>


<template>
  <section
    class="result-view"
    aria-labelledby="results-title"
  >
    <!-- 약 선택 화면으로 돌아가기 -->
    <RouterLink
      class="back-link"
      :to="{ name: 'register' }"
    >
      <AppIcon
        name="arrow-left"
        :size="20"
        aria-hidden="true"
      />

      약 다시 선택하기
    </RouterLink>

    <!-- 페이지 제목 -->
    <h1
      id="results-title"
      class="page-title"
      tabindex="-1"
    >
      병용 주의사항 조회 결과
    </h1>

    <!-- 결과 영역 -->
    <div
      class="result-content"
      :aria-busy="loading"
    >
      <!-- 조회 중 -->
      <div
        v-if="loading"
        class="panel result-state"
        role="status"
      >
        <span class="loading-spinner" aria-hidden="true"></span>

        <p>조합별 주의사항을 불러오는 중이에요.</p>
      </div>

      <!-- 조회 실패 -->
      <div
        v-else-if="failed"
        class="panel result-state"
      >
        <AppIcon
          name="warning"
          :size="36"
          class="error-icon"
          aria-hidden="true"
        />

        <h2 role="status">
          결과를 불러오지 못했어요.
        </h2>

        <p>잠시 후 다시 시도해 주세요.</p>

        <button
          class="button retry"
          type="button"
          @click="retry++"
        >
          <AppIcon
            name="refresh"
            :size="19"
            aria-hidden="true"
          />

          다시 시도
        </button>
      </div>

      <!-- 조회 성공 -->
      <template v-else-if="result?.pairs.length">
        <!-- 결과 요약 대문 -->
        <ResultSummary
          :candidate-name="med.candidate.name"
          :highest-level="result.highestLevel"
          :pairs="result.pairs"
        />

        <!-- 적어 준 증상과 진료 우선 안내 -->
        <SymptomNotice :symptom="med.symptom" />

        <a class="chat-jump" href="#result-chat">
          AI에게 조회 결과 물어보기
          <AppIcon name="chevron-down" :size="18" />
        </a>

        <!-- 상세 결과 및 저장 영역 -->
        <div class="result-grid">
          <!-- 조합별 주의사항 -->
          <section
            class="pairs panel"
            aria-labelledby="pair-heading"
          >
            <h2 id="pair-heading">
              조합별 주의사항
            </h2>

            <PairCard
              v-for="pair in result.pairs"
              :key="pair.medicine.id"
              :pair="pair"
              :candidate="med.candidate"
            />
          </section>

          <!-- 현재 복용약 저장 -->
          <SaveForm
            ref="saveForm"
            v-if="auth.isLoggedIn"
            :medicines="med.currentMeds"
            :candidate-name="med.candidate.name"
            :saving="saving"
            @save="save"
          />
          <aside v-else class="panel save-panel">
            <h2>현재 복용약 저장</h2>
            <p>로그인 후 저장할 수 있어요.</p>
            <RouterLink class="button" :to="{ name: 'login' }">로그인하기</RouterLink>
          </aside>
        </div>

        <AiChatCard
          :key="JSON.stringify([auth.member?.memberId, med.candidate.id, med.currentMeds.map(m => m.id), med.symptom])"
          :current-meds="med.currentMeds"
          :candidate="med.candidate"
          :symptom="med.symptom"
        />
      </template>

      <!-- 선택된 약이 없는 경우 -->
      <div
        v-else
        class="panel result-state"
      >
        <AppIcon
          name="pill"
          :size="36"
          aria-hidden="true"
        />

        <p>복용 중인 약과 비교할 약을 선택해 주세요.</p>

        <RouterLink
          class="button"
          :to="{ name: 'register' }"
        >
          약 선택하기
        </RouterLink>
      </div>
    </div>

    <!-- 의료 정보 안내 -->
    <div class="medical-notice">
      <AppIcon
        name="info"
        :size="18"
        aria-hidden="true"
      />

      <p>
        이약저약은 등록된 의약품 정보를 바탕으로 병용 주의사항을 안내해요.
        개인의 건강 상태나 복용량에 따라 주의사항이 달라질 수 있으므로
        복용 전 의사·약사와 상담해 주세요.
      </p>
    </div>
  </section>
</template>


<style scoped>
.chat-jump {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 14px;
  background: var(--p100);
  color: var(--p600);
  font-weight: 700;
  border-radius: 16px;
}

@media (min-width: 960px) {
  .chat-jump { display: none; }

  :global(#main:has(#result-chat)) {
    --chat-width: clamp(324px, 28vw, 400px);
    --result-width: calc(var(--content-width) + var(--chat-width) + 2 * var(--page-padding) + 24px);
    max-width: var(--result-width);
    padding-left: calc(var(--page-padding) + var(--chat-width) + 24px);
    padding-top: 20px;
    min-height: calc(100dvh - var(--header-height));
  }
}

@media (min-width: 960px) and (max-width: 1299px) {
  .result-view .result-grid { grid-template-columns: minmax(0, 1fr); }
}

/* =========================================
   01. 결과 페이지 전체
   ========================================= */

.result-view {
  width: 100%;
  max-width: var(--content-width);

  margin-inline: auto;
}


/* =========================================
   02. 뒤로가기 링크
   ========================================= */

.back-link {
  display: inline-flex;
  align-items: center;

  min-height: 44px;

  gap: 8px;

  color: var(--secondary);

  font-size: var(--font-md);
  font-weight: var(--weight-medium);

  text-decoration: none;

  transition: color var(--transition-fast);
}

.back-link:hover {
  color: var(--p700);
}


/* =========================================
   03. 페이지 제목
   ========================================= */

.page-title {
  margin: 12px 0 24px;

  color: var(--ink);

  font-size: var(--font-4xl);
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
}


/* =========================================
   04. 결과 콘텐츠
   ========================================= */

.result-content {
  display: grid;

  grid-template-columns: minmax(0, 1fr);

  gap: 24px;

  min-width: 0;
}


/* =========================================
   05. 상세 결과 및 저장 영역
   ========================================= */

.result-grid {
  display: grid;

  grid-template-columns:
    minmax(0, 1.65fr)
    minmax(320px, 1fr);

  align-items: start;

  gap: var(--card-gap);

  min-width: 0;
}

.result-grid > * {
  min-width: 0;
}


/* =========================================
   06. 조합별 주의사항 카드
   ========================================= */

.pairs {
  min-width: 0;

  padding: 28px;

  border-radius: var(--radius-card);
}

.pairs h2 {
  margin: 0 0 22px;

  color: var(--ink);

  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);
}


/* =========================================
   07. 조회 중 및 오류 화면
   ========================================= */

.result-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  min-height: 300px;

  gap: 14px;

  padding: 40px 24px;

  color: var(--secondary);

  text-align: center;
}

.result-state h2 {
  margin: 0;

  color: var(--ink);

  font-size: var(--font-xl);
  font-weight: var(--weight-semibold);
}

.result-state p {
  margin: 0;

  line-height: 1.7;

  word-break: keep-all;
}

.error-icon {
  color: var(--danger-text);
}

.retry {
  margin-top: 8px;
}


/* =========================================
   08. 로딩 스피너
   ========================================= */

.loading-spinner {
  width: 38px;
  height: 38px;

  border: 4px solid var(--p100);
  border-top-color: var(--p500);
  border-radius: 50%;

  animation: spin 0.8s linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}


/* =========================================
   09. 의료 정보 안내
   ========================================= */

.medical-notice {
  display: flex;
  align-items: flex-start;
  justify-content: center;

  gap: 8px;

  margin-top: 28px;

  color: var(--secondary);

  font-size: var(--font-sm);
  line-height: 1.7;
}

.medical-notice > :first-child {
  flex-shrink: 0;

  margin-top: 3px;
}

.medical-notice p {
  margin: 0;

  word-break: keep-all;
}


/* =========================================
   10. 태블릿
   ========================================= */

@media (max-width: 919px) {
  .result-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}


/* =========================================
   11. 모바일
   ========================================= */

@media (max-width: 767px) {
  .back-link {
    font-size: 14px;
  }

  .page-title {
    margin: 8px 0 18px;

    font-size: 25px;
  }

  .result-content {
    gap: 24px;
  }

  .result-grid {
    gap: 16px;
  }

  .pairs {
    padding: 20px;

    border-radius: 20px;
  }

  .pairs h2 {
    margin-bottom: 20px;

    font-size: 20px;
  }

  .medical-notice {
    margin-top: 22px;

    font-size: 13px;
  }

  .result-state {
    min-height: 240px;

    padding: 32px 18px;
  }
}

@media (max-width: 375px) {
  .page-title {
    font-size: 22px;
  }

  .pairs {
    padding: 16px;
  }
}
</style>
