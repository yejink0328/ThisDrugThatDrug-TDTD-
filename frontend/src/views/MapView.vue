<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { categories, loadMaps, nearby } from '@/api/kakaoMap'

const props = defineProps({ embedded: Boolean })
const key = import.meta.env.VITE_KAKAO_MAP_JS_KEY?.trim()
let visibility
const canvas = ref(null)
const list = ref(null)
const query = ref('')
const area = ref('서울시청')
const category = ref('PM9')
const results = ref([])
const selected = ref(null)
const ready = ref(false)
const busy = ref(false)
const error = ref('')
let maps, map, places, center, observer, pin
let markers = []
let version = 0

function clearMarkers() {
  markers.forEach(marker => marker.setMap(null))
  markers = []
}

function select(index, fromMap = false) {
  selected.value = index
  markers.forEach((marker, i) => {
    marker.getContent().classList.toggle('chosen', i === index)
    marker.setZIndex(i === index ? 3 : 1)
  })
  map.panTo(markers[index].getPosition())
  if (fromMap) list.value.children[index].scrollIntoView({ block: 'nearest' })
  else canvas.value.scrollIntoView({ block: 'nearest' })
}

async function search(point = center, label = area.value) {
  const id = ++version
  center = point
  area.value = label
  error.value = ''
  busy.value = true
  selected.value = null
  results.value = []
  clearMarkers()
  map.setCenter(point)
  pin.setPosition(point)
  try {
    const items = await nearby(maps, places, category.value, point)
    if (id !== version) return
    const bounds = new maps.LatLngBounds()
    bounds.extend(point)
    items.forEach((item, index) => {
      const position = new maps.LatLng(Number(item.y), Number(item.x))
      bounds.extend(position)
      const button = document.createElement('button')
      button.className = 'place-pin'
      button.type = 'button'
      button.textContent = String(index + 1)
      button.setAttribute('aria-label', item.place_name)
      button.onclick = () => select(index, true)
      markers.push(new maps.CustomOverlay({ map, position, content: button, clickable: true, zIndex: 1 }))
    })
    if (items.length) map.setBounds(bounds, 40, 40, 40, 40)
    else map.setLevel(5)
    results.value = items
  } catch {
    if (id === version) error.value = '주변 정보를 가져오지 못했어요. 잠시 후 다시 시도해 주세요.'
  } finally {
    if (id === version) busy.value = false
  }
}

function searchHere() {
  search(map.getCenter(), '지도 중심')
}

function locate(automatic = false) {
  if (!navigator.geolocation) {
    error.value = '위치를 사용할 수 없어요. 지역명이나 역 이름을 검색해 주세요.'
    return
  }
  const id = ++version
  busy.value = true
  error.value = ''
  navigator.geolocation.getCurrentPosition(({ coords }) => {
    if (id === version) search(new maps.LatLng(coords.latitude, coords.longitude), '내 위치')
  }, () => {
    if (id !== version) return
    if (automatic) {
      search()
      return
    }
    busy.value = false
    error.value = '위치를 확인하지 못했어요. 위치 권한을 허용하거나 지역명을 검색해 주세요.'
  }, { timeout: 10000, maximumAge: 60000 })
}

function findArea() {
  const term = query.value.trim()
  if (!term) return
  const id = ++version
  busy.value = true
  error.value = ''
  places.keywordSearch(term, (items, status) => {
    if (id !== version) return
    if (status !== maps.services.Status.OK || !items.length) {
      busy.value = false
      error.value = status === maps.services.Status.ZERO_RESULT
        ? '장소를 찾지 못했어요. 역이나 건물 이름으로 다시 검색해 주세요.'
        : '검색에 실패했어요. 연결 상태를 확인해 주세요.'
      return
    }
    const first = items[0]
    search(new maps.LatLng(Number(first.y), Number(first.x)), first.place_name)
  })
}

async function init() {
  if (!key) {
    error.value = '지도 서비스 설정이 완료되지 않아 지도를 표시할 수 없어요.'
    return
  }
  const id = ++version
  busy.value = true
  error.value = ''
  try {
    maps = await loadMaps(key)
    if (id !== version) return
    center = new maps.LatLng(37.5663, 126.9779)
    map = new maps.Map(canvas.value, { center, level: 5 })
    places = new maps.services.Places()
    pin = new maps.CustomOverlay({ map, position: center, content: '<span class="origin-pin" title="검색 기준점"></span>' })
    map.addControl(new maps.ZoomControl(), maps.ControlPosition.RIGHT)
    observer = new ResizeObserver(() => map.relayout())
    observer.observe(canvas.value)
    const permission = await navigator.permissions?.query({ name: 'geolocation' }).catch(() => null)
    if (id !== version) return
    ready.value = true
    if (permission?.state === 'granted' && navigator.geolocation) locate(true)
    else search()
  } catch {
    if (id !== version) return
    busy.value = false
    error.value = '지도를 불러오지 못했어요. 네트워크와 지도 설정을 확인해 주세요.'
  }
}

onMounted(() => {
  if (!props.embedded || !window.IntersectionObserver) return init()
  visibility = new IntersectionObserver(entries => {
    if (!entries.some(entry => entry.isIntersecting)) return
    visibility.disconnect()
    init()
  })
  visibility.observe(canvas.value)
})
onBeforeUnmount(() => {
  version++
  visibility?.disconnect()
  observer?.disconnect()
  clearMarkers()
  pin?.setMap(null)
})
</script>

<template>
  <section :class="{ embedded }" aria-label="주변 병의원·약국">
    <component :is="embedded ? 'h2' : 'h1'" tabindex="-1">주변 병의원·약국</component>
    <p>위치 권한을 허용하면 카카오맵에 현재 위치를 전달해 주변을 검색해요. 지역명으로도 찾을 수 있어요.</p>
    <form v-if="ready" @submit.prevent="findArea">
      <input v-model="query" type="search" aria-label="지역 또는 장소" placeholder="지역, 역, 건물 이름" maxlength="80" />
      <button class="button primary" :disabled="!query.trim()">검색</button>
      <button type="button" class="button" @click="locate()">내 위치</button>
    </form>
    <div class="layout" :class="{ unavailable: !ready }">
      <div class="surface">
        <div ref="canvas" class="canvas" aria-label="주변 장소 지도"></div>
        <button v-if="ready" class="button redo" @click="searchHere">이 위치에서 재검색</button>
        <div v-else class="fallback" role="status">
          <strong>{{ busy ? '지도를 불러오고 있어요…' : error }}</strong>
          <button v-if="key && !busy" class="button" @click="init">다시 시도</button>
        </div>
      </div>
      <div v-if="ready" class="panel">
        <div class="filters">
          <button v-for="(name, code) in categories" :key="code" class="button"
            :aria-pressed="category === code" @click="category = code; search()">{{ name }}</button>
        </div>
        <p class="scope">{{ area }} 기준 · 반경 2km · 가까운 순 최대 15곳</p>
        <p role="status">
          {{ error || (busy ? '찾고 있어요…' : results.length ? '' : '주변에 검색 결과가 없어요. 지도 위치를 옮겨 다시 검색해 주세요.') }}
        </p>
        <ol ref="list">
          <li v-for="(item, index) in results" :key="item.id" :class="{ active: selected === index }">
            <div class="place">
              <button type="button" class="pin-number" :aria-label="item.place_name + ' 지도에서 보기'"
                title="지도에서 보기" @click="select(index)">{{ index + 1 }}</button>
              <a class="place-name" :href="'https://place.map.kakao.com/' + item.id"
                target="_blank" rel="noopener noreferrer">
                {{ item.place_name }} <span aria-hidden="true">↗</span>
                <span class="sr-only">카카오맵 상세정보 새 탭에서 열기</span>
              </a>
              <small>{{ item.distance }}m</small>
            </div>
            <p>{{ item.road_address_name || item.address_name }}</p>
            <a v-if="item.phone" :href="'tel:' + item.phone">{{ item.phone }}</a>
          </li>
        </ol>
      </div>
    </div>
    <p class="foot">장소 정보 제공 · 카카오맵　방문 전 운영 시간과 진료 여부를 전화로 확인해 주세요.</p>
  </section>
</template>

<style scoped>
.embedded { margin-top: 44px; }
h1, h2 { font-size: clamp(24px, 3vw, 34px); color: var(--ink); margin: 0 0 6px; }
p { margin: 0; color: var(--secondary); line-height: 1.6; overflow-wrap: anywhere; }
form, .filters { display: flex; gap: 8px; }
form { margin-top: 20px; }
input {
  flex: 1; min-width: 0; max-width: 480px; border: 1px solid var(--border-input);
  border-radius: 16px; background: white; padding: 0 14px; color: var(--ink);
}
.button.primary, .button[aria-pressed="true"] { color: white; background: var(--p600); }
.layout {
  display: grid; grid-template-columns: minmax(0, 1fr) minmax(335px, 36%);
  gap: 16px; margin: 20px 0 14px; --height: clamp(460px, 64vh, 740px);
}
.layout.unavailable { grid-template-columns: 1fr; --height: 320px; }
.surface, .panel {
  border: 1px solid var(--border); background: white; border-radius: 24px;
  height: var(--height); min-width: 0; overflow: hidden;
}
.surface { position: relative; isolation: isolate; }
.canvas { height: 100%; position: relative; z-index: 0; }
.fallback {
  position: absolute; inset: 0; padding: 24px; text-align: center;
  display: grid; justify-items: center; align-content: center; gap: 16px;
}
.redo {
  position: absolute; top: 14px; left: 50%; translate: -50% 0;
  background: white; color: var(--p600); box-shadow: 0 3px 14px #18234229;
  white-space: nowrap; min-height: 40px; padding: 8px 16px;
}
.panel { display: flex; flex-direction: column; padding: 18px; }
.filters button { flex: 1; }
.scope, .foot { font-size: 14px; }
.scope { margin: 14px 0; }
ol { list-style: none; overflow-y: auto; margin: 0; padding: 0; }
li { padding: 16px 10px; border-top: 1px solid var(--border); }
li.active { background: var(--mint-light); border-radius: 14px; }
.place {
  display: flex; align-items: center; gap: 9px; text-align: left; width: 100%;
  color: var(--ink); font-size: 17px; overflow-wrap: anywhere;
}
.place small { margin-left: auto; color: var(--mint-text); white-space: nowrap; }
.place-name { padding: 7px 0; font-size: inherit; color: var(--ink); line-height: 1.4; }
.place-name:hover, .place-name:focus-visible { color: var(--p600); text-decoration: underline; }
.place-name span[aria-hidden] { color: var(--p600); font-size: 15px; }
.pin-number { padding: 0; border: 0; }
.pin-number, .canvas :deep(.place-pin) {
  display: grid; place-items: center; flex: none; width: 30px; height: 30px;
  font: bold 14px sans-serif; border-radius: 50%; background: var(--p600); color: white;
}
.canvas :deep(.place-pin), .canvas :deep(.origin-pin) {
  border: 2px solid white; box-shadow: 0 2px 8px #18234255;
}
.canvas :deep(.origin-pin) {
  display: block; width: 18px; height: 18px; background: var(--mint); border-radius: 50%;
}
.canvas :deep(.chosen), .active .pin-number { background: var(--mint-text); }
.canvas :deep(.chosen) { transform: scale(1.25); }
li p { font-size: 14px; margin: 6px 0; }
a { display: inline-block; color: var(--p600); font-size: 14px; font-weight: 700; padding: 6px; }
@media (max-width: 767px) {
  .layout { grid-template-columns: 1fr; --height: clamp(280px, 42vh, 410px); }
  .panel { height: auto; padding: 14px; }
  form .button { padding-inline: 12px; white-space: nowrap; }
  input { font-size: 16px; }
}
</style>
