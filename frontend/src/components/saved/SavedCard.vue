<script setup>
// 상세 화면과 사이드바에서 저장 기록 한 건을 표시합니다.
// 버튼 클릭은 부모에게 알려 목록 갱신과 화면 이동을 맡깁니다.
defineProps({
  record: { type: Object, required: true },
  loadingId: { type: String, default: null },
  compact: { type: Boolean, default: false },
})
const emit = defineEmits(['load', 'remove'])
const dateFormat = new Intl.DateTimeFormat('ko-KR')
</script>

<template>
  <article class="panel" :class="compact ? 'drawer-record' : 'saved-card'">
    <h3 v-if="compact">{{ record.name }}</h3>
    <h2 v-else>{{ record.name }}</h2>
    <p v-if="compact" class="caption">{{ record.medicines.map(medicine => medicine.name).join(', ') }}</p>
    <p class="caption">
      <time :datetime="record.savedAt">{{ dateFormat.format(new Date(record.savedAt)) }}</time>
      <span v-if="!compact">저장</span> · 복용약 {{ record.medicines.length }}개
    </p>
    <!-- 기존 MedList가 완성되기 전까지 화면 안에서 읽기 전용 목록을 표시합니다. -->
    <ul v-if="!compact" class="medicines">
      <li v-for="medicine in record.medicines" :key="medicine.id">
        <p class="med-name">{{ medicine.name }}</p>
        <p class="caption">{{ medicine.ingredient }}</p>
      </li>
    </ul>
    <div class="saved-actions">
      <button
        class="button"
        type="button"
        :disabled="loadingId !== null"
        :aria-label="`${record.name} 불러오기`"
        @click="emit('load', record)"
      >
        {{ loadingId === record.id ? '불러오는 중…' : '불러오기' }}
      </button>
      <button
        class="button ghost danger-outline"
        type="button"
        :disabled="loadingId !== null"
        :aria-label="`${record.name} 삭제`"
        data-saved-delete
        @click="emit('remove', record.id)"
      >
        삭제
      </button>
    </div>
  </article>
</template>

<style scoped>
.saved-card > .caption {
  margin-top: 8px;
}
.medicines {
  display: grid;
  gap: 8px;
  margin: 16px 0 0;
  padding: 0;
  list-style: none;
}
.medicines li {
  padding: 8px 12px;
  border: 1px solid var(--border);
}
.saved-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 16px;
}
.saved-actions .button {
  flex: 1;
}
.danger-outline {
  color: var(--danger-text);
}
.danger-outline:hover {
  background: var(--danger-light);
}
.drawer-record {
  padding: 16px;
  background: var(--bg);
}
.drawer-record h3 {
  font-size: 16px;
  line-height: 24px;
}
.drawer-record .caption {
  margin-top: 4px;
}
</style>
