<script setup>
import { nextTick, ref, useId, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getDrugsByIds } from '@/api/drugApi'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useSavedStore } from '@/stores/useSavedStore'
import SavedCard from '@/components/saved/SavedCard.vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { getSavedCombination } from '@/api/savedApi'
import { useAuthStore } from '@/stores/useAuthStore'

const props = defineProps({
  drawerOnly: { type: Boolean, default: false },
})
const emit = defineEmits(['loaded'])
const saved = useSavedStore()
const med = useMedStore()
const auth = useAuthStore()
const router = useRouter()
const loadingId = ref(null)
const deletingIds = ref(new Set())
const dialog = ref(null)
const selected = ref(null)
const titleId = useId()
const notice = ref('')

watch(() => med.sessionVersion, () => {
  dialog.value?.close()
  selected.value = null
  notice.value = ''
}, { flush: 'sync' })

function requestDelete(id) {
  if (deletingIds.value.has(id) || loadingId.value !== null) return
  selected.value = saved.records.find(record => record.id === id)
  if (selected.value) nextTick(() => {
    if (selected.value) dialog.value?.showModal()
  })
}

function confirmDelete() {
  const record = selected.value
  dialog.value.close()
  selected.value = null
  if (record) void remove(record.id, props.drawerOnly)
}
// 저장한 약 ID를 기존 API에 넘긴 뒤, 조회된 약들을 등록 화면 스토어에 넣습니다.
async function load(record) {
  if (loadingId.value !== null) return
  notice.value = ''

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
      toast.show('먹고 있는 약은 최대 15개까지 추가할 수 있어요.')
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

    const missing = combination.medicines.filter((_, index) => !orderedMedicines[index])
    if (missing.length) {
      const names = missing.map(item => item.name || '이름 미상').join(', ')
      notice.value = `약 정보를 찾지 못했어요 (${names}). 기존에 추가한 약은 그대로예요. 잠시 후 다시 시도해 주세요.`
      toast.show('일부 약 정보가 없어 조합을 불러오지 못했어요.')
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
      toast.show('내 약 목록에서 찾을 수 없어요.')
      await saved.fetchRecords()
      return
    }

    toast.show('내 약 목록을 불러오지 못했어요. 다시 시도해 주세요.')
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
  notice.value = ''

  try {
    const removed = await saved.removeRecord(id)

    if (!removed || version !== med.sessionVersion) return

    toast.show('내 약 목록에서 삭제했어요.')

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

    if (!error.response) {
      notice.value = '연결이 끊겨 삭제 여부를 확인하지 못했어요. 목록을 새로고침해 주세요.'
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
      <h1 id="history-title" ref="heading" class="page-title" tabindex="-1">내 약 목록</h1>
    <span class="history-count">{{ saved.records.length }}개</span>
  </div>

    <p v-if="notice" class="operation-notice" role="alert">{{ notice }}</p>
    <div v-if="saved.loading || saved.failed" class="storage-note" role="status">
      <AppIcon
        name="info"
        :size="20"
        aria-hidden="true"
      />
      <p>
        {{ saved.loading ? '내 약 목록을 불러오는 중이에요.' : '내 약 목록을 불러오지 못했어요.' }}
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
        @remove="requestDelete"
      />
      <div v-if="!saved.loading && !saved.failed && !saved.records.length" class="panel history-empty">
        <span class="empty-bookmark" aria-hidden="true">
          <AppIcon name="bookmark" :size="32" />
        </span>
        <h2>아직 내 약 목록이 비어 있어요.</h2>
        <p>
          약 선택 화면에서 먹고 있는 약을 추가한 뒤
          내 약 목록에 저장해 보세요.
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
      <p v-if="notice" class="operation-notice" role="alert">{{ notice }}</p>
      <p v-if="saved.loading || saved.failed" class="storage-note" role="status">
        {{ saved.loading ? '내 약 목록을 불러오는 중이에요.' : '내 약 목록을 불러오지 못했어요.' }}
      </p>
      <button v-if="saved.failed" class="button" @click="saved.fetchRecords()">다시 시도</button>
      <p v-if="!saved.loading && !saved.failed && !saved.records.length" class="empty">내 약 목록이 비어 있어요.</p>
    <SavedCard
      v-for="record in saved.records"
      :key="record.id"
      :record="record"
      :loading-id="loadingId"
      compact
      @load="load"
      @remove="requestDelete"
    />
  </div>
  <dialog ref="dialog" class="delete-confirm" :aria-labelledby="titleId"
    @cancel.stop @close="selected = null">
    <h2 :id="titleId">내 약 목록에서 삭제할까요?</h2>
    <p>‘{{ selected?.name }}’ 조합은 삭제하면 복구할 수 없어요.</p>
    <div>
      <button type="button" class="button" autofocus @click="dialog.close()">취소</button>
      <button type="button" class="button danger" @click="confirmDelete">삭제하기</button>
    </div>
  </dialog>
</template>
<style scoped>
.operation-notice {
  padding: 14px;
  background: var(--p50);
  border-radius: 14px;
  overflow-wrap: anywhere;
}
.delete-confirm {
  width: min(390px, calc(100vw - 32px));
  margin: auto;
  padding: clamp(20px, 5vw, 32px);
  border: 0;
  border-radius: 24px;
  color: var(--body);
  text-align: center;
  line-height: 1.65;
  overflow-wrap: anywhere;
}
.delete-confirm::backdrop { background: rgba(22, 30, 60, .4); }
.delete-confirm h2 { margin: 0; font-size: 21px; color: var(--button-text); }
.delete-confirm div { display: flex; gap: 12px; margin-top: 24px; }
.delete-confirm .button { flex: 1; min-height: 46px; padding: 10px; }
.delete-confirm .danger { background: var(--danger-light); color: var(--danger-text); }
.delete-confirm .danger:hover { background: var(--danger-text); color: white; }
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

  /* 카드 높이를 억지로 맞추지 않아 빈 공간이 생기지 않게 */
  align-items: start;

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
