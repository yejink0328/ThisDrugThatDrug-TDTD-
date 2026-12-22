<script setup>
import { nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getDrugsByIds } from '@/api/drugApi'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useSavedStore } from '@/stores/useSavedStore'
import SavedCard from '@/components/saved/SavedCard.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getSavedCombination } from '@/api/savedApi'
import { useAuthStore } from '@/stores/useAuthStore'

defineProps({
  drawerOnly: { type: Boolean, default: false },
})
const emit = defineEmits(['loaded'])
const saved = useSavedStore()
const med = useMedStore()
const auth = useAuthStore()
const router = useRouter()
const loadingId = ref(null)
const deletingIds = ref(new Set())
// 저장한 약 ID를 기존 API에 넘긴 뒤, 조회된 약들을 등록 화면 스토어에 넣습니다.
async function load(record) {
  if (loadingId.value !== null) return

  if (!auth.isLoggedIn) {
    toast.show('로그인 후 이용할 수 있어요.')
    return
  }

  const version = med.sessionVersion

  loadingId.value = record.id

  try {
    // 서버에서 현재 회원의 저장 조합을 다시 조회합니다.
    const combination = await getSavedCombination(record.id)

    if (version !== med.sessionVersion) return

    const ids = combination.medicines.map(medicine =>
      String(medicine.id),
    )

    if (!ids.length) {
      toast.show('저장된 약 정보가 없어요.')
      return
    }

    if (ids.length > 15) {
      toast.show('현재 복용약은 최대 15개까지 등록할 수 있어요.')
      return
    }

    // 현재 의약품 정보 조회
    const medicines = await getDrugsByIds(ids)

    if (version !== med.sessionVersion) return

    // 저장 당시 약품 순서 유지
    const medicineMap = new Map(
      medicines.map(medicine => [
        String(medicine.id),
        medicine,
      ]),
    )

    const orderedMedicines = ids.map(id =>
      medicineMap.get(id),
    )

    // 일부 약품을 조회하지 못하면 기존 복용약 유지
    if (orderedMedicines.some(medicine => !medicine)) {
      toast.show(
        '일부 약 정보를 찾을 수 없어 조합 전체를 불러오지 못했어요.',
      )
      return
    }

    med.setCurrentMeds(orderedMedicines)
    med.clearCandidate()

    emit('loaded')

    await router.push({ name: 'register' })

    if (version !== med.sessionVersion) return

    toast.show(`‘${combination.name}’을 불러왔어요.`)
  } catch (error) {
    if (version !== med.sessionVersion) return

    if (error.response?.status === 401) {
      auth.member = null
      toast.show('로그인이 만료됐어요. 다시 로그인해 주세요.')
      return
    }

    if (error.response?.status === 404) {
      toast.show('저장한 약 조합을 찾을 수 없어요.')
      await saved.fetchRecords()
      return
    }

    toast.show('약 조합을 불러오지 못했어요. 다시 시도해 주세요.')
  } finally {
    loadingId.value = null
  }
}

const toast = useToastStore()
const heading = ref(null)
const list = ref(null)
const drawerList = ref(null)

// 삭제된 버튼 대신 다음 기록의 삭제 버튼 또는 화면 제목에 포커스를 둡니다.
// 저장한 약 조합 삭제
async function remove(id, fromDrawer = false) {
  if (deletingIds.value.has(id)) return

  const version = med.sessionVersion

  const index = saved.records.findIndex(
    record => String(record.id) === String(id),
  )

  deletingIds.value.add(id)

  try {
    const removed = await saved.removeRecord(id)

    if (!removed || version !== med.sessionVersion) return

    toast.show('저장한 조합을 삭제했어요.')

    await nextTick()

    if (version !== med.sessionVersion) return

    // 삭제한 카드의 다음 버튼 또는 이전 버튼으로 포커스 이동
    const container = fromDrawer
      ? drawerList.value
      : list.value

    const buttons = container?.querySelectorAll(
      '[data-saved-delete]',
    )

    const fallback = fromDrawer
      ? container?.closest('dialog')
          ?.querySelector('.drawer-heading button')
      : heading.value

    const target = buttons?.[
      Math.min(index, buttons.length - 1)
    ] ?? fallback

    target?.focus()
  } catch (error) {
    if (error.response?.status === 401) {
      toast.show('로그인이 만료됐어요. 다시 로그인해 주세요.')
      return
    }

    if (version !== med.sessionVersion) return

    if (error.response?.status === 404) {
      toast.show('이미 삭제되었거나 찾을 수 없는 조합이에요.')
      return
    }

    toast.show('삭제하지 못했어요. 다시 시도해 주세요.')
  } finally {
    deletingIds.value.delete(id)
  }
}
</script>
<template>
  <section v-if="!drawerOnly" aria-labelledby="history-title" class="history-view">
    <div class="history-heading">
      <h1 id="history-title" ref="heading" class="page-title" tabindex="-1">저장한 조합</h1>
    <span class="history-count">{{ saved.records.length }}개</span>
  </div>

  <!-- 임시 저장 안내 -->
    <div v-if="saved.loading || saved.failed" class="storage-note" role="status">
      <AppIcon
        name="info"
        :size="20"
        aria-hidden="true"
      />
      <p>
        {{ saved.loading ? '저장 내역을 불러오는 중이에요.' : '저장 내역을 불러오지 못했어요.' }}
      </p>
      <button v-if="saved.failed" class="button" @click="saved.fetchRecords()">다시 시도</button>
    </div>
    <!-- 저장한 약 조합 목록 -->
    <div ref="list" class="saved-grid">
      <SavedCard
        v-for="record in saved.records"
        :key="record.id"
        :record="record"
        :loading-id="loadingId"
        @load="load"
        @remove="remove($event)"
      />
      <div v-if="!saved.loading && !saved.failed && !saved.records.length" class="panel history-empty">
        <span class="empty-bookmark" aria-hidden="true">
          <AppIcon name="bookmark" :size="32" />
        </span>
        <h2>아직 저장한 복용약이 없어요.</h2>
        <p>
          병용 주의사항을 조회한 뒤
          현재 복용약을 저장해 보세요.
        </p>
        <RouterLink
          class="button"
          :to="{ name: 'register' }"
        >
          약 등록하러 가기

          <AppIcon
            name="arrow-right"
            :size="18"
            aria-hidden="true"
          />
        </RouterLink>
      </div>
    </div>
    <!-- 메인으로 돌아가기 -->
    <RouterLink
      v-if="saved.records.length"
      class="home-link"
      :to="{ name: 'register' }"
    >
      <AppIcon
        name="arrow-left"
        :size="18"
        aria-hidden="true"
      />

      처음 화면
    </RouterLink>
  </section>


    
    <!-- 사이드바-->
    <div v-else ref="drawerList" class="tdtd-drawer-records">
      <p v-if="saved.loading || saved.failed" class="storage-note" role="status">
        {{ saved.loading ? '저장 내역을 불러오는 중이에요.' : '저장 내역을 불러오지 못했어요.' }}
      </p>
      <button v-if="saved.failed" class="button" @click="saved.fetchRecords()">다시 시도</button>
      <p v-if="!saved.loading && !saved.failed && !saved.records.length" class="empty">저장한 복용약이 없어요.</p>
    <SavedCard
      v-for="record in saved.records"
      :key="record.id"
      :record="record"
      :loading-id="loadingId"
      compact
      @load="load"
      @remove="remove($event, true)"
    />
  </div>
</template>
<style scoped>
/* =========================================
   01. 저장 내역 페이지
   ========================================= */

.history-view {
  width: 100%;
  max-width: var(--content-width);

  margin-inline: auto;
}


/* =========================================
   02. 페이지 제목 및 저장 개수
   ========================================= */

.history-heading {
  display: flex;
  align-items: center;

  gap: 12px;

  margin-bottom: 26px;
}

.history-heading .page-title {
  margin: 0;

  color: var(--ink);

  font-size: var(--font-4xl);
  font-weight: var(--weight-bold);
  line-height: 1.4;
  letter-spacing: var(--spacing-title);
}

.history-count {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  min-height: 32px;

  padding: 5px 11px;

  border-radius: 10px;

  background: var(--p50);

  color: var(--p700);

  font-size: 15px;
  font-weight: var(--weight-semibold);
}


/* =========================================
   03. 저장 조합 카드 그리드
   ========================================= */

.saved-grid {
  display: grid;

  grid-template-columns: repeat(2, minmax(0, 1fr));

  align-items: stretch;

  gap: 22px;

  min-width: 0;
}


/* =========================================
   04. 임시 저장 안내
   ========================================= */

.storage-note {
  display: flex;
  align-items: flex-start;

  gap: 10px;

  margin: 0 0 20px;
  padding: 16px 18px;

  border-radius: 14px;

  background: var(--warning-light);

  color: var(--warning-text);

  font-size: 14px;
  line-height: 1.7;
}

.storage-note > :first-child {
  flex-shrink: 0;
}

.storage-note p {
  margin: 0;

  word-break: keep-all;
  overflow-wrap: anywhere;
}


/* =========================================
   05. 저장 기록 없음
   ========================================= */

.history-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  grid-column: 1 / -1;

  min-height: 340px;

  padding: 48px 24px;

  text-align: center;
}

.empty-bookmark {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  width: 68px;
  height: 68px;

  border-radius: 22px;

  background: var(--p50);

  color: var(--p700);
}

.history-empty h2 {
  margin: 20px 0 8px;

  color: var(--ink);

  font-size: var(--font-2xl);
  font-weight: var(--weight-semibold);
}

.history-empty p {
  margin: 0;

  color: var(--secondary);

  font-size: var(--font-md);
  line-height: 1.7;

  word-break: keep-all;
}

.history-empty .button {
  margin-top: 24px;
}


/* =========================================
   06. 처음 화면 링크
   ========================================= */

.home-link {
  display: inline-flex;
  align-items: center;

  min-height: 44px;

  gap: 8px;

  margin-top: 20px;

  color: var(--secondary);

  font-size: 15px;
  font-weight: var(--weight-medium);

  text-decoration: none;

  transition: color var(--transition-fast);
}

.home-link:hover {
  color: var(--p700);
}


/* =========================================
   07. 사이드바 내부 목록
   ========================================= */

.tdtd-drawer-records {
  display: grid;

  grid-template-columns: minmax(0, 1fr);

  gap: 16px;

  min-width: 0;
}


/* =========================================
   08. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .history-heading {
    gap: 10px;

    margin-bottom: 20px;
  }

  .history-heading .page-title {
    font-size: 25px;
  }

  .history-count {
    min-height: 28px;

    padding: 4px 9px;

    font-size: 13px;
  }

  .saved-grid {
    grid-template-columns: minmax(0, 1fr);

    gap: 16px;
  }

  .history-empty {
    min-height: 300px;

    padding: 36px 18px;
  }

  .history-empty h2 {
    font-size: 19px;
  }

  .history-empty p {
    font-size: 14px;
  }

  .storage-note {
    padding: 14px;

    font-size: 13px;
  }

  .home-link {
    margin-top: 16px;

    font-size: 14px;
  }
}
</style>
