<template>
  <div class="search">
    <label :for="inputId">{{ label }}</label>

    <div class="input-wrap">
      <AppIcon name="search" />
      <input
        :id="inputId"
        ref="inputEl"
        type="text"
        :value="query"
        :placeholder="placeholder"
        autocomplete="off"
        role="combobox"
        aria-autocomplete="list"
        :aria-expanded="open"
        :aria-controls="listId"
        :aria-describedby="helpId"
        :aria-activedescendant="activeId"
        @input="onInput"
        @focus="runSearch"
        @blur="close"
        @keydown="onKeydown"
      />
    </div>

    <div
      v-show="open"
      :id="listId"
      class="dropdown"
      role="listbox"
      :aria-label="listLabel"
      @pointerdown="onDropdownPointerDown"
    >
      <div v-if="errorMessage" class="no-results" role="presentation">
        {{ errorMessage }}
      </div>

      <template v-else-if="items.length">
        <div
          v-for="(drug, index) in items"
          :id="optionId(index)"
          :key="drug.id"
          class="option"
          role="option"
          :aria-selected="index === active"
          @click="choose(index)"
          @pointermove="active !== index && highlight(index)"
        >
        <div class="med-name">{{ drug.name }}</div>
          <div v-if="drug.ingredient || drug.company" class="caption">
            {{ drug.ingredient || drug.company }}
          </div>
        </div>
      </template>

      <div v-else class="no-results" role="presentation">
        '{{ query }}' 검색 결과가 없어요. 다른 이름으로 검색해 보세요.
      </div>
    </div>

    <p :id="helpId" class="sr-only">
      위아래 방향키로 이동하고 Enter로 선택하세요. Escape로 닫을 수 있어요.
    </p>
    <div class="sr-only" role="status" aria-live="polite">{{ status }}</div>
  </div>
</template>

<style scoped>
.search {
  position: relative;
  margin-top: 24px;
}
label {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  line-height: 20px;
  font-weight: 500;
}
.input-wrap {
  position: relative;
}
.input-wrap > .icon {
  position: absolute;
  top: 14px;
  left: 12px;
  pointer-events: none;
  color: var(--secondary);
}
input[type='text'] {
  width: 100%;
  min-width: 0;
  height: 52px;
  padding: 12px 16px 12px 48px;
  border: 1px solid var(--border);
  background: var(--white);
  color: var(--ink);
}
input::placeholder {
  color: var(--secondary);
  opacity: 1;
}
input[type='text']:focus {
  outline: none;
  border-color: var(--p500);
  box-shadow: 0 0 0 4px var(--p100);
}
.dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  margin-top: 4px;
  z-index: 15;
  border: 1px solid var(--p300);
  box-shadow: 0 4px 16px var(--surface);
  max-height: 288px;
  overflow: auto;
  background: var(--white);
}
.option {
  min-height: 44px;
  padding: 12px 16px;
  border-left: 4px solid transparent;
  border-bottom: 1px solid var(--border);
  cursor: pointer;
}
.option:last-child {
  border-bottom: 0;
}
.option:hover,
.option[aria-selected='true'] {
  background: var(--p50);
  border-left-color: var(--p500);
}
.no-results {
  padding: 16px;
  color: var(--secondary);
}
</style>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref } from 'vue'
import AppIcon from '@/components/common/AppIcon.vue'
import { searchDrugs } from '@/api/drugApi'

const props = defineProps({
  name: { type: String, required: true }, // 'current' | 'candidate' (id를 구분하는 용도)
  label: { type: String, default: '약 이름' },
  placeholder: { type: String, default: '' },
  listLabel: { type: String, required: true }, // 스크린리더가 읽는 검색 결과 설명
})

const emit = defineEmits(['select'])

const inputId = `q-${props.name}`
const listId = `options-${props.name}`
const helpId = `search-help-${props.name}`
const optionId = index => `option-${props.name}-${index}`

const inputEl = ref(null)
const query = ref('')
const items = ref([])
const active = ref(-1) // 키보드·마우스로 강조된 항목 번호
const open = ref(false)
const errorMessage = ref('')
const status = ref('') // 스크린리더용 안내 문구

const activeId = computed(() =>
  active.value >= 0 ? optionId(active.value) : undefined,
)

let requestId = 0 // 가장 최근 요청만 반영하기 위한 번호
let timer = null // 입력이 멈췄는지 감지하는 타이머 (debounce)

function close() {
  clearTimeout(timer)
  requestId++ // 아직 오지 않은 응답은 무시
  open.value = false
  items.value = []
  active.value = -1
  errorMessage.value = ''
}

async function runSearch() {
  const keyword = query.value.trim()
  if (!keyword) {
    close()
    return
  }

  const current = ++requestId

  try {
    const result = await searchDrugs(keyword)
    if (current !== requestId) return

    items.value = result
    errorMessage.value = ''
    status.value = result.length
      ? `${result.length}개의 검색 결과가 있어요.`
      : '검색 결과가 없어요.'
  } catch {
    if (current !== requestId) return

    items.value = []
    errorMessage.value = '검색 중 문제가 생겼어요. 잠시 후 다시 시도해 주세요.'
    status.value = errorMessage.value
  }

  active.value = -1
  open.value = true
}

async function highlight(index) {
  active.value = index
  await nextTick()
  document.getElementById(optionId(index))?.scrollIntoView({ block: 'nearest' })
}

function choose(index) {
  const drug = items.value[index]
  if (!drug) return

  emit('select', drug)
  query.value = ''
  close()
  inputEl.value?.focus()
}

function onInput(event) {
  query.value = event.target.value
  
  clearTimeout(timer)
  if(!query.value.trim()) {
    close()
    return
  }
  //입력이 300ms 멈췄을 때만 검색 (타자마다 요청이 가지 않도록)
  timer = setTimeout(runSearch, 300)
}

function onKeydown(event) {
  if (event.isComposing) return // 한글 조합 중에는 키 동작 무시

  if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
    event.preventDefault()

    if (!open.value) {
      runSearch()
      return
    }
    if (!items.value.length) return

    const step = event.key === 'ArrowDown' ? 1 : -1
    const next =
      active.value < 0
        ? step === 1 ? 0 : items.value.length - 1
        : (active.value + step + items.value.length) % items.value.length

    highlight(next)
  } else if (event.key === 'Enter' && open.value && items.value.length) {
    event.preventDefault()
    choose(active.value < 0 ? 0 : active.value)
  } else if (event.key === 'Escape' || event.key === 'Tab') {
    close()
  }
}

// 목록을 누를 때 입력창이 포커스를 잃지 않도록 합니다.
function onDropdownPointerDown(event) {
  if (event.target.closest('.option')) event.preventDefault()
}

// 부모가 검색창으로 포커스를 옮길 때 사용
defineExpose({ focus: () => inputEl.value?.focus() })
</script>
