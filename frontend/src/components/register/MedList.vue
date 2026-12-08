<template>
  <ul ref="listEl" class="meds" :aria-label="label">
    <li v-for="(drug, index) in meds" :key="drug.id" class="med">
      <div class="med-copy">
        <div class="med-name">{{ drug.name }}</div>
        <div v-if="drug.ingredient || drug.company" class="caption">
          {{ drug.ingredient || drug.company }}
        </div>
      </div>

      <button
        v-if="removable"
        class="icon-button remove"
        type="button"
        :aria-label="`${drug.name} 삭제`"
        @click="onRemove(drug, index)"
      >
        <AppIcon name="close" />
      </button>
    </li>

    <li v-if="!meds.length && emptyText" class="empty">{{ emptyText }}</li>
  </ul>
</template>

<style scoped>
.meds {
  display: grid;
  gap: 8px;
  list-style: none;
  padding: 0;
  margin: 16px 0 0;
}
.med {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 8px 8px 16px;
  background: var(--white);
  border: 1px solid var(--border);
  min-width: 0;
}
.med-copy {
  flex: 1;
  min-width: 0;
}
.remove {
  margin-left: auto;
  color: var(--danger-text);
}
.remove:hover {
  background: var(--danger-light);
  border-color: var(--danger);
}
</style>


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