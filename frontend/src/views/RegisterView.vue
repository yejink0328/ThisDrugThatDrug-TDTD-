<script setup>
import { computed, onMounted, ref } from 'vue'//로그인 API-> onMounted 추가
import { useRouter } from 'vue-router'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useAuthStore } from '@/stores/useAuthStore' //로그인 API
import kakaoLoginImage from '@/assets/kakao/kakao_login_light.png'  //로그인이미지
import MedSearch from '@/components/register/MedSearch.vue'
import MedList from '@/components/register/MedList.vue'
import MedicalCenterBadge from '@/components/common/MedicalCenterBadge.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import NoticeBox from '@/components/common/NoticeBox.vue'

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
  if (!med.currentMeds.length) return '복용 중인 약을 1개 이상 등록해 주세요.'
  if (!med.candidate) return '함께 먹을 약을 선택해 주세요.'
  return ''
})

function onSelectCurrent(drug) {
  const result = med.addCurrent(drug)
  toast.show(
    result === 'duplicate' ? '이미 등록한 약이에요' : `${drug.name}을 추가했어요`,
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

    <div class="registration-grid">
      <section class="panel" aria-labelledby="current-heading">
        <div class="panel-heading">
          <span class="step" aria-hidden="true">1</span>
          <div>
            <h2 id="current-heading">현재 복용 중인 약</h2>
            <p class="caption">약 이름을 검색해 목록에서 선택해 주세요.</p>
          </div>
        </div>

        <MedSearch
          ref="currentSearch"
          name="current"
          placeholder="예: 타이레놀"
          list-label="현재 복용 중인 약 검색 결과"
          @select="onSelectCurrent"
        />
        <MedList
          :meds="med.currentMeds"
          label="현재 복용 중인 약 목록"
          empty-text="아직 등록한 약이 없어요. 위에서 약을 검색해 추가해 주세요."
          @remove="onRemoveCurrent"
          @emptied="currentSearch?.focus()"
        />
      </section>

      <section class="panel" aria-labelledby="candidate-heading">
        <div class="panel-heading">
          <span class="step" aria-hidden="true">2</span>
          <div>
            <h2 id="candidate-heading">함께 먹을지 고민하는 약</h2>
            <p class="caption">한 가지만 등록할 수 있어요.</p>
          </div>
        </div>

        <MedSearch
          ref="candidateSearch"
          name="candidate"
          placeholder="예: 부루펜"
          list-label="함께 먹을지 고민하는 약 검색 결과"
          @select="onSelectCandidate"
        />
        <MedList
          :meds="candidateList"
          label="함께 먹을지 고민하는 약 목록"
          @remove="onRemoveCandidate"
          @emptied="candidateSearch?.focus()"
        />

        <button
          class="button primary-action"
          type="button"
          aria-describedby="check-hint"
          :disabled="!med.canCheck"
          @click="goResult"
        >
          먹어도 되는지 검색하러 가기
        </button>
        <p id="check-hint" class="caption hint">{{ hint }}</p>
      </section>
    </div>

    <NoticeBox title="샘플 판정은 실제 복용 안전성을 보장하지 않아요.">
      이 앱은 샘플 약 정보로 동작하는 시안이에요. 실제 복용 판단은 반드시
      의사·약사와 상담해 주세요.
    </NoticeBox>
  </section>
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

.hero-mascot {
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

  .hero-mascot {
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

  .hero-mascot {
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

  .hero-mascot {
    top: 38px;
    right: 0;

    transform: scale(0.36);
  }
}

.registration-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 420px), 1fr));
  gap: 32px;
  align-items: start;
}
.registration-grid > .panel {
  background: var(--bg);
  border: 0;
}
.panel-heading {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}
.panel-heading .caption {
  margin-top: 4px;
}
.step {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  flex: none;
  background: var(--p100);
  color: var(--p500);
  font-weight: 700;
}
.primary-action {
  width: 100%;
  min-height: 56px;
  margin-top: 32px;
}
.primary-action:hover:not(:disabled) {
  box-shadow: inset 0 0 0 2px var(--p300);
}
.primary-action:active:not(:disabled) {
  transform: translateY(2px);
  box-shadow: none;
}
.primary-action:disabled {
  background: var(--surface);
  color: var(--secondary);
  border-color: var(--disabled);
  box-shadow: none;
}
.hint {
  margin-top: 8px;
  text-align: center;
}

@media (max-width: 560px) {
  .panel-heading {
    gap: 8px;
  }
}
/* 초소형 모바일 대응 */
@media (max-width: 350px) {
  .hero-title {
    font-size: 19px;
  }
}
</style>
