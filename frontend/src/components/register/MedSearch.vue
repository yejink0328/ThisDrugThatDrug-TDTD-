<template>
  <div class="search">
    <!-- 스크린리더용 검색창 설명 -->
    <label :for="inputId" class="sr-only">{{ label }}</label>
    <!-- 검색 입력창 -->
    <div class="input-wrap">
      <AppIcon name="search" :size="22" class="search-icon" aria-hidden="true"/>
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
        @focus="onFocus"
        @blur="onBlur"
        @keydown="onKeydown"
      />
      <!-- 검색어 지우기 -->
      <button
        v-if="query"
        type="button"
        class="clear-button"
        aria-label="검색어 지우기"
        @pointerdown.prevent
        @click="clearSearch"
      >
        <AppIcon name="close" :size="20" aria-hidden="true" />
      </button>
    </div>

    <!-- 검색 결과 드롭다운 -->
    <div
      v-show="open"
      :id="listId"
      class="dropdown"
      role="listbox"
      :aria-label="listLabel"
      @pointerdown="onDropdownPointerDown"
    >
      <!-- 검색 오류 -->
      <div v-if="errorMessage" class="search-message search-error" role="presentation">
        <AppIcon name="warning" :size="24" aria-hidden="true" />
        <p>{{ errorMessage }}</p>
      </div>

      <!-- 검색 결과 -->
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
        <!-- 알약 아이콘 -->
         <span class="medicine-icon" aria-hidden="true">
            <AppIcon name="pill" :size="23" />
          </span>
        <!-- 약 이름 및 성분 -->
          <div class="medicine-info">
            <div class="med-name">
              {{ drug.name }}
            </div>  
            <div
              v-if="drug.ingredient || drug.company"
              class="medicine-caption"
            >
              {{ drug.ingredient || drug.company }}
            </div>
          </div>
         <!-- 추가 아이콘 -->
          <span class="add-icon" aria-hidden="true">
            <AppIcon name="plus" :size="21" />
          </span>
        </div>
      </template> 

        <div v-else class="search-message" role="presentation">
          <AppIcon name="search" :size="24" aria-hidden="true" />
          <p>
            '{{ query }}'에 대한 검색 결과가 없어요.
          </p>
          <span>
            약 봉투에 적힌 제품명으로 다시 검색해 주세요.
            아직 등록되지 않은 약은 검색되지 않을 수 있어요.
          </span>
        </div>
      </div>

    <p :id="helpId" class="sr-only">
      위아래 방향키로 이동하고 Enter로 선택하세요. Esc로 닫을 수 있어요.
    </p>
    <div class="sr-only" role="status" aria-live="polite">{{ status }}</div>
  </div>
</template>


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
let blurTimer = null // 포커스를 잃은 뒤 목록을 닫기까지 잠깐 기다리는 타이머

function close() {
  clearTimeout(timer)
  clearTimeout(blurTimer)
  requestId++ // 아직 오지 않은 응답은 무시
  open.value = false
  items.value = []
  active.value = -1
  errorMessage.value = ''
}

// 검색어 초기화 및 입력창 포커스 복원
function clearSearch() {
  query.value = ''
  close()
  status.value = ''
  inputEl.value?.focus()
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
      : '검색 결과가 없어요. 제품명을 확인해 주세요. 아직 등록되지 않은 약은 검색되지 않을 수 있어요.'
    } catch {
      if (current !== requestId) return

      items.value = []
      errorMessage.value = '약 정보를 불러오지 못했어요. 인터넷 연결을 확인하고 잠시 후 다시 시도해 주세요.'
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
  clearTimeout(blurTimer) // 아이폰: 항목을 누르면 입력창이 먼저 포커스를 잃으므로, 닫히기 전에 선택을 처리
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
  timer = setTimeout(runSearch, 100)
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

// 포커스를 잃으면 바로 닫지 않고 잠깐 기다립니다.
// 아이폰 사파리는 목록을 누를 때 pointerdown 의 preventDefault 로도 포커스 이동을 막지 못해서,
// 바로 닫으면 목록이 비워진 뒤에 클릭이 처리되어 약이 추가되지 않습니다.
function onBlur() {
  clearTimeout(blurTimer)
  blurTimer = setTimeout(close, 200)
}

function onFocus() {
  clearTimeout(blurTimer)
  runSearch()
}

// 목록을 누를 때 입력창이 포커스를 잃지 않도록 합니다. (안드로이드·데스크톱)
function onDropdownPointerDown(event) {
  if (event.target.closest('.option')) event.preventDefault()
}

onBeforeUnmount(() => {
  clearTimeout(timer)
  clearTimeout(blurTimer)
})

// 부모가 검색창으로 포커스를 옮길 때 사용
defineExpose({ focus: () => inputEl.value?.focus() })
</script>

<style scoped>
/* =========================================
   01. 검색 영역
   ========================================= */

.search {
  position: relative;

  width: 100%;
  min-width: 0;

  margin-top: 20px;
}


/* =========================================
   02. 검색 입력창
   ========================================= */

.input-wrap {
  position: relative;

  display: flex;
  align-items: center;

  width: 100%;
  min-width: 0;
}

.search-icon {
  position: absolute;
  left: 16px;

  flex-shrink: 0;

  color: var(--muted);

  pointer-events: none;

  transition: color var(--transition-fast);
}

.input-wrap input[type='text'] {
  width: 100%;
  min-width: 0;
  min-height: var(--input-height);

  padding: 12px 48px;

  border: 1px solid var(--border-input);
  border-radius: 14px;

  background: #fff;

  color: var(--ink);

  font-size: var(--font-md);
  font-weight: var(--weight-regular);
  line-height: 1.5;
  letter-spacing: var(--spacing-body);

  transition:
    border-color var(--transition-fast),
    box-shadow var(--transition-fast);
}

.input-wrap input[type='text']:placeholder-shown {
  padding-right: 14px;
}

.input-wrap input::placeholder {
  color: var(--placeholder);
  opacity: 1;
}

.input-wrap input[type='text']:hover {
  border-color: var(--accent);
}

.input-wrap input[type='text']:focus {
  outline: none;

  border-color: var(--accent);

  box-shadow: 0 0 0 3px var(--accent-light);
}

.input-wrap:focus-within .search-icon {
  color: var(--ink);
}


/* =========================================
   03. 검색어 지우기 버튼
   ========================================= */

.clear-button {
  position: absolute;
  right: 5px;

  display: inline-flex;
  align-items: center;
  justify-content: center;

  width: 44px;
  height: 44px;
  min-height: 0;

  padding: 0;

  border: none;
  border-radius: var(--radius-circle);

  background: transparent;

  color: var(--secondary);

  box-shadow: none;

  cursor: pointer;

  transition:
    background-color var(--transition-fast),
    color var(--transition-fast);
}

.clear-button:hover {
  background: var(--accent-light);
  color: var(--accent-text);
}

.clear-button:active {
  transform: scale(0.94);
}


/* =========================================
   04. 자동완성 드롭다운
   ========================================= */

.dropdown {
  position: absolute;
  top: calc(100% + 8px);
  right: 0;
  left: 0;

  z-index: var(--z-dropdown);

  max-height: 320px;

  padding: 8px;

  overflow-x: hidden;
  overflow-y: auto;

  border: 1px solid var(--border-soft);
  border-radius: var(--radius-lg);

  background: #fff;

  box-shadow: var(--shadow-dropdown);

  overscroll-behavior: contain;

  scrollbar-width: thin;
  scrollbar-color: var(--border-input) transparent;
}


/* =========================================
   05. 검색 결과 개별 항목
   ========================================= */

.option {
  display: flex;
  align-items: center;

  min-width: 0;
  min-height: 76px;

  gap: 14px;

  padding: 12px 14px;

  border-radius: var(--radius-md);

  cursor: pointer;

  transition: background-color var(--transition-fast);
}

.option + .option {
  margin-top: 2px;
}

.option[aria-selected='true'] {
  background: var(--accent-light);
}


/* =========================================
   06. 알약 아이콘
   ========================================= */

.medicine-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 44px;
  height: 44px;

  border-radius: 14px;

  background: var(--accent-light);

  color: var(--accent-text);
}


/* =========================================
   07. 약 이름 및 성분 정보
   ========================================= */

.medicine-info {
  display: flex;
  flex-direction: column;

  flex: 1;

  min-width: 0;

  gap: 4px;
}

.med-name {
  color: var(--ink);

  font-size: var(--font-md);
  font-weight: var(--weight-semibold);
  line-height: 1.5;
  letter-spacing: var(--spacing-body);

  overflow-wrap: anywhere;
}

.medicine-caption {
  color: var(--secondary);

  font-size: var(--font-sm);
  font-weight: var(--weight-regular);
  line-height: 1.5;
  letter-spacing: var(--spacing-caption);

  overflow-wrap: anywhere;
}


/* =========================================
   08. 약 추가 아이콘
   ========================================= */

.add-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;

  flex-shrink: 0;

  width: 32px;
  height: 32px;

  color: var(--secondary);

  transition:
    color var(--transition-fast),
    transform var(--transition-fast);
}

.option[aria-selected='true'] .add-icon {
  color: var(--accent-text);

  transform: scale(1.08);
}


/* =========================================
   09. 검색 결과 없음 및 오류
   ========================================= */

.search-message {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;

  min-width: 0;
  min-height: 132px;

  gap: 6px;

  padding: 24px 16px;

  color: var(--secondary);

  text-align: center;
}

.search-message p {
  max-width: 100%;

  margin: 4px 0 0;

  color: var(--ink);

  font-size: var(--font-md);
  font-weight: var(--weight-medium);
  line-height: 1.6;

  overflow-wrap: anywhere;
}

.search-message span {
  font-size: var(--font-sm);
  line-height: 1.6;
}

.search-error {
  color: var(--danger-text);
}

.search-error p {
  color: var(--danger-text);
}


/* =========================================
   10. 모바일 반응형
   ========================================= */

@media (max-width: 767px) {
  .search {
    margin-top: 16px;
  }

  .input-wrap input[type='text'] {
    padding-left: 46px;

    border-radius: 13px;

    font-size: 16px;
  }

  .search-icon {
    left: 14px;
  }

  .clear-button {
    right: 3px;
  }

  .dropdown {
    position: relative;
    inset: auto;

    max-height: 280px;

    margin-top: 8px;
    padding: 8px;

    border-radius: 14px;
  }

  .option {
    min-height: 72px;

    gap: 10px;

    padding: 10px 12px;

    border-radius: 10px;
  }

  .medicine-icon {
    width: 38px;
    height: 38px;

    border-radius: 12px;
  }

  .med-name {
    font-size: 16px;
  }

  .medicine-caption {
    font-size: 13px;
  }

  .add-icon {
    width: 28px;
    height: 28px;
  }
}


/* =========================================
   11. 작은 모바일 화면
   ========================================= */

@media (max-width: 375px) {
  .option {
    gap: 8px;

    padding: 10px 8px;
  }

  .medicine-icon {
    width: 34px;
    height: 34px;
  }

  .med-name {
    font-size: 15px;
  }

  .medicine-caption {
    font-size: 12px;
  }

  .input-wrap input::placeholder {
    font-size: 14px;
  }
}
</style>