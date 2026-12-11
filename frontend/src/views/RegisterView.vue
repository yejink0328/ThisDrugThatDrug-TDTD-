<script setup>
import { computed, onMounted, ref } from 'vue'//로그인 API-> onMounted 추가
import { useRouter } from 'vue-router'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useAuthStore } from '@/stores/useAuthStore' //로그인 API
import MedSearch from '@/components/register/MedSearch.vue'
import MedList from '@/components/register/MedList.vue'
import MedicalCenterBadge from '@/components/common/MedicalCenterBadge.vue'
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
    <div class="hero">
      <div class="hero-copy">
        <h1 id="register-title" tabindex="-1">이 약, 같이 먹어도 될까요?</h1>
        <p class="lead">
          지금 먹는 약과 함께 먹을지 고민하는 약을 등록하면 병용 여부를 확인해 드려요.
        </p>
      </div>
      
      <!-- 로그인 -->
      <p v-if="authLoading" role="status">
        로그인 상태 확인 중…
      </p>

      <div v-else-if="auth.isLoggedIn">
        <span>{{ auth.member.memberId }}번 회원님, 안녕하세요.</span>

        <button
          class="button"
          type="button"
          :disabled="logoutPending"
          @click="signOut"
        >
          {{ logoutPending ? '로그아웃 중…' : '로그아웃' }}
        </button>
      </div>

      <RouterLink v-else class="button" :to="{ name: 'login' }">
        카카오 로그인/회원가입
      </RouterLink>

      <MedicalCenterBadge />
      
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
.hero {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 48px;
}
.hero-copy {
  flex: 1 1 440px;
  min-width: 0;
  max-width: 720px;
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
  .hero {
    flex-direction: column;
    align-items: stretch;
    gap: 24px;
  }
  .hero-copy {
    flex: auto;
    max-width: 100%;
  }
  .medical-center {
    align-self: flex-end;
  }
  .panel-heading {
    gap: 8px;
  }
}
</style>
