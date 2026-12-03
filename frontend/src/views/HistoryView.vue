<script setup>
import { nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getDrugsByIds } from '@/api/drugApi'
import { useMedStore } from '@/stores/useMedStore'
import { useToastStore } from '@/stores/useToastStore'
import { useSavedStore } from '@/stores/useSavedStore'
import SavedCard from '@/components/saved/SavedCard.vue'
defineProps({
  drawerOnly: { type: Boolean, default: false },
})
const emit = defineEmits(['loaded'])
const saved = useSavedStore()
const med = useMedStore()
const router = useRouter()
const loadingId = ref(null)
// 저장한 약 ID를 기존 API에 넘긴 뒤, 조회된 약들을 등록 화면 스토어에 넣습니다.
async function load(record) {
  if (loadingId.value !== null) return
  loadingId.value = record.id
  try {
    const ids = record.medicines.map(medicine => medicine.id)
    const medicines = await getDrugsByIds(ids) 
    if (!medicines.length) {
      toast.show('불러올 수 있는 약 정보가 없어요.')
      return
    }
    med.setCurrentMeds(medicines)
    emit('loaded')
    await router.push({ name: 'register' })
    toast.show(
      medicines.length < ids.length
        ? '조회 가능한 약 정보만 불러왔어요.'
        : `‘${record.name}’을(를) 불러왔어요.`,
    )
  } catch {
    toast.show('약 정보를 불러오지 못했어요. 다시 시도해 주세요.')
  } finally {
    loadingId.value = null
  }
}
const toast = useToastStore()
const heading = ref(null)
const list = ref(null)
const drawerList = ref(null)
// 삭제된 버튼 대신 다음 기록의 삭제 버튼 또는 화면 제목에 포커스를 둡니다.
async function remove(id, fromDrawer = false) {
  const index = saved.records.findIndex(record => record.id === id)
  saved.removeRecord(id)
  toast.show('저장한 조합을 삭제했어요.')
  await nextTick()
  const container = fromDrawer ? drawerList.value : list.value
  const buttons = container?.querySelectorAll('[data-saved-delete]')
  const fallback = fromDrawer ? container?.closest('dialog')?.querySelector('.drawer-heading button') : heading.value
  const target = buttons?.[Math.min(index, buttons.length - 1)] ?? fallback
  target?.focus()
}
</script>
<template>
  <section v-if="!drawerOnly" aria-labelledby="history-title">
    <RouterLink class="button ghost" :to="{ name: 'register' }">← 처음 화면</RouterLink>
    <h1 id="history-title" ref="heading" class="page-title" tabindex="-1">저장한 조합</h1>
    <p class="lead">저장한 조합을 확인하고, 불러오거나 삭제할 수 있어요.</p>
    <p v-if="saved.memoryOnly" class="caption storage-note" role="status">
      지금은 임시 저장만 가능해요. 새로고침하거나 창을 닫으면 저장 내역이 사라질 수 있어요.
    </p>
    <div ref="list" class="saved-grid">
      <SavedCard
        v-for="record in saved.records"
        :key="record.id"
        :record="record"
        :loading-id="loadingId"
        @load="load"
        @remove="remove($event)"
      />
      <p v-if="!saved.records.length" class="empty">저장한 복용약이 없어요. 결과 화면에서 저장해 보세요.</p>
    </div>
  </section>

  <!-- 사이드바에서는 저장 기록을 간단한 카드로 표시합니다. -->
  <div v-else ref="drawerList" class="tdtd-drawer-records">
    <p v-if="saved.memoryOnly" class="caption" role="status">
      이 창에서만 임시 저장돼요.
    </p>
    <p v-if="!saved.records.length" class="empty">저장한 복용약이 없어요.</p>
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
.saved-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(min(100%, 300px), 1fr));
  align-items: start;
  gap: 24px;
  margin-top: 32px;
}
.saved-grid > .empty {
  grid-column: 1 / -1;
}
.storage-note {
  margin-top: 16px;
  color: var(--warning-text);
}
.tdtd-drawer-records {
  display: grid;
  gap: 16px;
}
</style>
