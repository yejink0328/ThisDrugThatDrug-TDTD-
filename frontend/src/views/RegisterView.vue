<script setup>
import { computed, onMounted, ref } from 'vue'//로그인 API-> onMounted 추가
import { useRouter } from 'vue-router'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useAuthStore } from '@/stores/useAuthStore' //로그인 API
import MedSearch from '@/components/register/MedSearch.vue'
import MedList from '@/components/register/MedList.vue'
import SymptomField from '@/components/register/SymptomField.vue'
import MedicalCenterBadge from '@/components/common/MedicalCenterBadge.vue'
import MapView from '@/views/MapView.vue'
import AppIcon from '@/components/common/AppIcon.vue'

// 현재 복용약 최대 등록 개수
const MAX_CURRENT_MEDS = 15

const router = useRouter()
const med = useMedStore()
const toast = useToastStore()

const currentSearch = ref(null)
const candidateSearch = ref(null)

const auth = useAuthStore() //로그인 API
const authLoading = ref(true)
const logoutPending = ref(false)

// MedList는 배열을 받으므로 후보약 하나를 배열로 감쌉니다.
const candidateList = computed(() => (med.candidate ? [med.candidate] : []))

const hint = computed(() => {
  if (!med.currentMeds.length) return '현재 복용 중인 약을 1개 이상 등록해 주세요.'
  if (!med.candidate) return '비교할 약을 1개 선택해 주세요.'
  return ''
})

function onSelectCurrent(drug) {
  if (med.currentMeds.length >= MAX_CURRENT_MEDS) {
    toast.show(`현재 복용약은 최대 ${MAX_CURRENT_MEDS}개까지 등록할 수 있어요.`)
    return
  }

  const result = med.addCurrent(drug)

  toast.show(
    result === 'duplicate'
      ? '이미 등록한 약이에요'
      : `${drug.name}을 추가했어요`,
  )
}

function onSelectCandidate(drug) {
  med.setCandidate(drug)
}

function onRemoveCurrent(id) {
  med.removeCurrent(id)
  toast.show('약을 삭제했어요')
}

function onRemoveCandidate() {
  med.clearCandidate()
  toast.show('약을 삭제했어요')
}

function goResult() {
  router.push({ name: 'result' })
}

// 새로고침 후 로그인 상태 복원
onMounted(async () => {
  try {
    await auth.refresh()
  } catch {
    // 첫 화면에서는 로그인 안내를 띄우지 않음
    auth.member = null
  } finally {
    authLoading.value = false
  }
})

async function signOut() {
  if (logoutPending.value) return

  logoutPending.value = true

  try {
    await auth.signOut()
    toast.show('로그아웃했어요.')
  } catch {
    toast.show('로그아웃하지 못했어요. 다시 시도해 주세요.')
  } finally {
    logoutPending.value = false
  }
}
//로그인
</script>

<template>
  <section aria-labelledby="register-title">
    <!-- 메인 배너 -->
    <div class="hero">

      <!-- 배너 문구 -->
      <div class="hero-copy">

        <div class="hero-tag">
          <AppIcon
            name="pill"
            :size="16"
          />

          <span>약물 병용 정보</span>
        </div>

        <h1
          id="register-title"
          class="hero-title"
          tabindex="-1"
        >
          약을 함께 복용할 때,
          <span>주의할 점은?</span>
        </h1>

        <p class="hero-description">
          현재 복용약과 비교할 약을 선택하면 조합별 주의사항을 알려드려요.
        </p>

      </div>


  <!-- 로그인 상태 안내 -->
  <p
    v-if="authLoading"
    class="sr-only"
    role="status"
  >
    로그인 상태 확인 중
  </p>


  <!-- 알약 캐릭터 -->
  <MedicalCenterBadge class="hero-mascot" />

</div>
    <!-- =====================================
     약 등록 영역
     ===================================== -->
    <div class="registration-grid">
      <!-- 01. 현재 복용 중인 약 -->
      <section class="panel medicine-panel current-panel" aria-labelledby="current-heading">
         <!-- 카드 제목 -->
        <div class="panel-heading">
          <span class="step" aria-hidden="true">1</span>
            <h2 id="current-heading">현재 복용 중인 약</h2>
            <!-- 현재 등록 개수 / 최대 등록 가능 개수 -->
            <span
              class="medicine-count"
              aria-live="polite"
              :aria-label="`최대 ${MAX_CURRENT_MEDS}개 중 ${med.currentMeds.length}개 등록`"
            >
              {{ med.currentMeds.length }}/{{ MAX_CURRENT_MEDS }}
            </span>
        </div>
        <!-- 카드 설명 -->
        <p class="panel-description">
          복용 중인 약을 최대 {{ MAX_CURRENT_MEDS }}개까지 추가해 주세요.
        </p>

        <!-- 현재 복용약 검색 -->
        <MedSearch
         :key="`current-${med.sessionVersion}`"
          ref="currentSearch"
          name="current"
          label="현재 복용약 이름"
          placeholder="약 이름 검색 (예: 타이레놀)"
          list-label="현재 복용 중인 약 검색 결과"
          @select="onSelectCurrent"
        />
        <!-- 현재 복용약 목록 -->
        <MedList
          :meds="med.currentMeds"
          label="현재 복용 중인 약 목록"
          empty-text="아직 추가한 약이 없어요."
          @remove="onRemoveCurrent"
          @emptied="currentSearch?.focus()"
        />
      </section>

      <!-- 02. 비교할 약 -->
      <section class="panel medicine-panel candidate-panel" aria-labelledby="candidate-heading">
        <!-- 카드 제목 -->
        <div class="panel-heading">
          <span class="step" aria-hidden="true">2</span>
            <h2 id="candidate-heading">비교할 약</h2>     
        <!-- 등록한 약 개수 -->
        <span
          v-if="candidateList.length > 0"
          class="medicine-count"
        >
        {{ candidateList.length }}개
        </span>
        </div>
        <!-- 카드 설명 -->
        <p class="panel-description">
          현재 복용약과 비교할 약 한 가지를 선택해 주세요.
        </p>

        <!-- 비교할 약 검색 -->
        <MedSearch
          :key="`candidate-${med.sessionVersion}`"
          ref="candidateSearch"
          name="candidate"
          label="비교할 약 이름"
          placeholder="약 이름 검색 (예: 부루펜)"
          list-label="비교할 약 검색 결과"
          @select="onSelectCandidate"
        />

        <!-- 비교할 약 목록 -->
        <MedList
          :meds="candidateList"
          label="비교할 약 목록"
          empty-text="비교할 약을 선택해 주세요."
          @remove="onRemoveCandidate"
          @emptied="candidateSearch?.focus()"
        />

        <!-- 약을 더하려는 이유(증상) -->
        <SymptomField />
        
      </section>
    </div>



      <!-- =====================================
          주의사항 조회 버튼
          ===================================== -->

      <div class="check-section">

        <button
          class="button primary-action check-button"
          type="button"
          aria-describedby="check-hint"
          :disabled="!med.canCheck"
          @click="goResult"
        >
          <span>주의사항 조회하기</span>

          <span class="check-arrow">
            <AppIcon
              name="arrow-right"
              :size="19"
              :stroke-width="2"
            />
          </span>
        </button>

        <!-- 화면 읽기 프로그램을 위한 안내 -->
        <p
          id="check-hint"
          class="sr-only"
          aria-live="polite"
        >
          {{ hint }}
        </p>

      </div>


      <!-- =====================================
          의료 정보 안내
          ===================================== -->

      <div class="medical-notice">

        <AppIcon
          name="info"
          :size="17"
        />

        <p>
          제공되는 정보는 등록된 의약품과 조회 가능한 성분을 기준으로 해요.
          실제 복용 여부는 의사·약사와 상담해 주세요.
        </p>

      </div>
  </section>
  <MapView embedded />
</template>

<style scoped>
/* =========================================
   01. 메인 배너
   ========================================= */

.hero {
  position: relative;
  isolation: isolate;

  display: flex;
  align-items: center;

  width: 100%;
  min-height: 202px;

  margin-bottom: var(--space-6);

  padding: 34px 46px;

  background: var(--gradient-hero);
  border-radius: var(--radius-hero);

  overflow: hidden;
}


/* =========================================
   02. 배너 텍스트 영역
   ========================================= */

.hero-copy {
  position: relative;
  z-index: 1;

  width: calc(100% - 320px);
  min-width: 0;
}


/* =========================================
   03. 배너 태그
   ========================================= */

.hero-tag {
  display: inline-flex;
  align-items: center;

  gap: 6px;

  width: fit-content;

  padding: 5px 12px;

  background: rgba(255, 255, 255, 0.72);
  color: #4845cf;

  border-radius: var(--radius-sm);

  font-size: var(--font-sm);
  font-weight: var(--weight-semibold);
  line-height: 1.4;
}


/* =========================================
   04. 배너 제목
   ========================================= */

.hero-title {
  margin-top: var(--space-2);

  color: var(--ink);

  font-size: var(--font-hero);
  font-weight: var(--weight-extrabold);
  line-height: 1.35;
  letter-spacing: var(--spacing-title);

  word-break: keep-all;
}

.hero-title span {
  white-space: nowrap;
}


/* =========================================
   05. 배너 설명
   ========================================= */

.hero-description {
  margin-top: 6px;

  color: #49577c;

  font-size: 17px;
  font-weight: var(--weight-regular);
  line-height: 1.6;

  word-break: keep-all;
}


/* =========================================
   06. 캐릭터 위치
   ========================================= */

.hero .hero-mascot {
  position: absolute;

  top: 50%;
  right: 46px;

  z-index: 0;

  transform: translateY(-50%);

  transform-origin: right center;
}


/* =========================================
   07. 태블릿
   ========================================= */

@media (max-width: 1023px) {
  .hero {
    min-height: 190px;

    padding: 28px 32px;
  }

  .hero-copy {
    width: calc(100% - 245px);
  }

  .hero-title {
    font-size: 30px;
  }

  .hero-description {
    font-size: var(--font-md);
  }

  .hero .hero-mascot {
    right: 28px;

    transform: translateY(-50%) scale(0.78);
  }
}


/* =========================================
   08. 모바일
   ========================================= */

@media (max-width: 767px) {
  .hero {
    display: block;

    min-height: 0;

    padding: 22px 20px;

    margin-bottom: var(--space-4);
  }

  .hero-copy {
    width: 100%;
  }

  .hero-tag {
    padding: 5px 10px;

    font-size: 13px;
  }

  .hero-title {
    max-width: calc(100% - 105px);

    margin-top: var(--space-3);

    font-size: var(--font-hero);
    line-height: 1.36;
  }

  .hero-title span {
    display: block;
  }

  .hero-description {
    margin-top: var(--space-3);

    font-size: 15px;
    line-height: 1.6;
  }

  .hero .hero-mascot {
    top: 38px;
    right: 3px;

    transform: scale(0.44);
    transform-origin: right top;
  }
}


/* =========================================
   09. 소형 모바일
   ========================================= */

@media (max-width: 375px) {
  .hero {
    padding: 20px 16px;
  }

  .hero-title {
    max-width: calc(100% - 92px);

    font-size: 21px;
  }

  .hero-description {
    font-size: 14px;
  }

  .hero .hero-mascot {
    top: 38px;
    right: 0;

    transform: scale(0.36);
  }
}

/* =========================================
   09. 약 등록 카드 레이아웃
   ========================================= */

.registration-grid {
  display: grid;

  grid-template-columns: repeat(2, minmax(0, 1fr));

  gap: var(--card-gap);

  align-items: stretch;
}


/* =========================================
   10. 약 등록 카드
   ========================================= */

.medicine-panel {
  min-width: 0;
  min-height: 356px;

  padding: 28px 30px;

  background: var(--surface-light);

  border-radius: var(--radius-card);
}


/* =========================================
   11. 현재 복용약 포인트 컬러
   ========================================= */

.current-panel {
  --accent: var(--p500);
  --accent-light: var(--p50);
  --accent-text: var(--p700);
}


/* =========================================
   12. 비교할 약 포인트 컬러
   ========================================= */

.candidate-panel {
  --accent: var(--mint);
  --accent-light: var(--mint-light);
  --accent-text: var(--mint-text);
}


/* =========================================
   13. 카드 제목 영역
   ========================================= */

.panel-heading {
  display: flex;
  align-items: center;

  min-width: 0;

  gap: 14px;
}

.panel-heading h2 {
  min-width: 0;

  color: var(--ink);

  font-size: var(--font-2xl);
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);
}


/* =========================================
   14. 숫자 태그
   ========================================= */

.step {
  display: inline-grid;
  place-items: center;

  width: 32px;
  height: 32px;

  flex-shrink: 0;

  background: var(--accent-light);
  color: var(--accent);

  border-radius: 10px;

  font-size: var(--font-md);
  font-weight: var(--weight-extrabold);
  line-height: 1;
}


/* =========================================
   15. 등록된 약 개수
   ========================================= */

.medicine-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  min-height: 28px;

  margin-left: auto;

  padding: 4px 11px;

  flex-shrink: 0;

  background: var(--accent-light);
  color: var(--accent-text);

  border-radius: var(--radius-sm);

  font-size: var(--font-sm);
  font-weight: var(--weight-bold);
  line-height: 1.4;

  white-space: nowrap;
}


/* =========================================
   16. 카드 안내 문구
   ========================================= */

.panel-description {
  margin-top: var(--space-2);

  color: var(--secondary);

  font-size: var(--font-md);
  font-weight: var(--weight-regular);
  line-height: var(--line-normal);

  word-break: keep-all;
}


/* =========================================
   17. 조회 버튼 영역
   ========================================= */

.check-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  margin-top: var(--space-7);
}


/* =========================================
   18. 주의사항 조회 버튼
   ========================================= */

.check-button.primary-action {
  position: relative;
  isolation: isolate;

  display: inline-flex;
  align-items: center;
  justify-content: center;

  width: fit-content;
  max-width: 100%;

  min-height: var(--button-height-lg);

  gap: 18px;

  padding: 10px 13px 10px 26px;

  border: 0;
  border-radius: var(--radius-full);

  background: var(--p100);
  color: var(--button-text);

  font-size: var(--font-lg);
  font-weight: var(--weight-bold);
  line-height: 1.4;

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast),
    box-shadow var(--transition-fast),
    transform var(--transition-fast);
}


/* 버튼 그라데이션 레이어 */

.check-button::before {
  content: "";

  position: absolute;
  inset: 0;

  z-index: -1;

  border-radius: inherit;

  background: var(--gradient-button);

  opacity: 1;

  transition: opacity var(--transition-fast);

  pointer-events: none;
}


/* =========================================
   19. 버튼 내부 화살표
   ========================================= */

.check-arrow {
  display: inline-grid;
  place-items: center;

  width: 30px;
  height: 30px;

  flex-shrink: 0;

  background: rgba(255, 255, 255, 0.65);
  color: var(--button-text);

  border-radius: var(--radius-circle);

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast),
    transform var(--transition-fast);
}


/* =========================================
   20. 조회 버튼 Hover
   ========================================= */

@media (hover: hover) and (pointer: fine) {
  .check-button.primary-action:not(:disabled):hover {
    background-color: var(--p600);
    color: var(--white);

    box-shadow: var(--shadow-button);

    transform: translateY(-2px);
  }

  .check-button:not(:disabled):hover::before {
    opacity: 0;
  }

  .check-button:not(:disabled):hover .check-arrow {
    background: rgba(255, 255, 255, 0.18);
    color: var(--white);

    transform: translateX(2px);
  }
}


/* =========================================
   21. 조회 버튼 키보드 선택
   ========================================= */

.check-button.primary-action:not(:disabled):focus-visible {
  background-color: var(--p600);
  color: var(--white);

  box-shadow: var(--shadow-button);
}

.check-button:not(:disabled):focus-visible::before {
  opacity: 0;
}

.check-button:not(:disabled):focus-visible .check-arrow {
  background: rgba(255, 255, 255, 0.18);
  color: var(--white);
}


/* =========================================
   22. 조회 버튼 클릭
   ========================================= */

.check-button.primary-action:not(:disabled):active {
  background-color: var(--p700);
  color: var(--white);

  transform: scale(0.98);

  box-shadow: none;
}

.check-button:not(:disabled):active::before {
  opacity: 0;
}

.check-button:not(:disabled):active .check-arrow {
  background: rgba(255, 255, 255, 0.18);
  color: var(--white);
}


/* =========================================
   23. 조회 버튼 비활성화
   ========================================= */

.check-button.primary-action:disabled {
  background: #e6eafa;
  color: var(--disabled-text);

  box-shadow: none;

  cursor: not-allowed;

  transform: none;
}

.check-button:disabled::before {
  opacity: 0;
}

.check-button:disabled .check-arrow {
  background: rgba(255, 255, 255, 0.55);
  color: var(--disabled-text);
}


/* =========================================
   24. 하단 의료 정보 안내
   ========================================= */

.medical-notice {
  display: flex;
  align-items: center;
  justify-content: center;

  gap: 7px;

  margin-top: 18px;

  color: var(--secondary);
}

.medical-notice p {
  font-size: 15px;
  font-weight: var(--weight-regular);
  line-height: var(--line-normal);

  text-align: center;
  word-break: keep-all;
}


/* =========================================
   25. 태블릿
   ========================================= */

@media (max-width: 1023px) {
  .medicine-panel {
    min-height: 330px;

    padding: var(--card-padding);
  }

  .panel-heading {
    gap: var(--space-3);
  }

  .panel-heading h2 {
    font-size: var(--font-xl);
  }

  .panel-description {
    font-size: 15px;
  }
}


/* =========================================
   26. 모바일
   ========================================= */

@media (max-width: 767px) {
  .registration-grid {
    grid-template-columns: minmax(0, 1fr);

    gap: var(--card-gap);
  }

  .medicine-panel {
    min-height: 0;

    padding: var(--card-padding);

    border-radius: var(--radius-card);
  }

  .panel-heading {
    gap: 10px;
  }

  .panel-heading h2 {
    font-size: 19px;
  }

  .step {
    width: 30px;
    height: 30px;

    font-size: 15px;
  }

  .medicine-count {
    min-height: 26px;

    padding: 4px 9px;

    font-size: 13px;
  }

  .panel-description {
    margin-top: 7px;

    font-size: 15px;
  }

  .check-section {
    margin-top: 22px;
  }

  .check-button.primary-action {
    min-height: 50px;

    padding: 10px 13px 10px 24px;

    font-size: 17px;

    gap: 16px;
  }

  .medical-notice {
    align-items: flex-start;

    margin-top: var(--space-4);

    padding-inline: var(--space-3);
  }

  .medical-notice p {
    font-size: 13px;
    text-align: left;
  }

  .medical-notice .icon {
    margin-top: 2px;
  }
}


/* =========================================
   27. 소형 모바일
   ========================================= */

@media (max-width: 375px) {
  .panel-heading {
    gap: var(--space-2);
  }

  .panel-heading h2 {
    font-size: var(--font-lg);
  }

  .panel-description {
    font-size: var(--font-sm);
  }

  .medicine-count {
    padding-inline: 8px;
  }

  .check-button.primary-action {
    font-size: var(--font-md);

    gap: var(--space-3);
  }

  .medical-notice {
    padding-inline: var(--space-1);
  }
}

/* 초소형 모바일 대응 */
@media (max-width: 350px) {
  .hero-title {
    font-size: 19px;
  }
}
</style>
