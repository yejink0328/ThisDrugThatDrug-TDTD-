import { defineStore } from 'pinia'
import { ref } from 'vue'
const storageKey = 'tdtd.saved-medicines.v1'
function isSavedRecord(record) {
  return record
    && typeof record.id === 'string'
    && typeof record.name === 'string'
    && typeof record.savedAt === 'string'
    && Number.isFinite(Date.parse(record.savedAt))
    && Array.isArray(record.medicines)
    && record.medicines.length > 0
    && record.medicines.every(medicine =>
      medicine
      && ['string', 'number'].includes(typeof medicine.id)
      && typeof medicine.name === 'string'
      && typeof medicine.ingredient === 'string',
    )
}
// 결과 화면, 저장 내역, 사이드바가 같은 목록을 공유합니다.
export const useSavedStore = defineStore('saved-medicines', () => {
  const records = ref([])
  const memoryOnly = ref(false)
  let sequence = 0
  // 저장소가 막혀 있거나 형식을 읽을 수 없으면 열린 앱에서만 기록을 유지합니다.
  try {
    const stored = JSON.parse(localStorage.getItem(storageKey) ?? '[]')
    if (!Array.isArray(stored) || !stored.every(isSavedRecord)) {
      throw new Error('저장 형식 오류')
    }
    records.value = stored
  } catch {
    memoryOnly.value = true
  }
  // 화면 목록을 바꾼 뒤 브라우저 저장소에도 기록합니다.
  function updateRecords(nextRecords) {
    records.value = nextRecords
    if (memoryOnly.value) return
    try {
      localStorage.setItem(storageKey, JSON.stringify(nextRecords))
    } catch {
      memoryOnly.value = true
    }
  }
  function addRecord(medicines, name = '') {
    if (!medicines.length) return 'empty'

    //사용중인 이름이면 name으로 등록못하도록
    //records에 저장되어있는 데이터 중 "name"만 뽑아서 usedName에 저장
    const usedNames = new Set(records.value.map(record => record.name.trim()))
    let recordName = name.trim();

    if(recordName) {
      if(usedNames.has(recordName)) return 'duplicate'
    } else {
      let number = records.value.length +1 //records 안에 있는 데이터의 수 +1
      while (usedNames.has(`복용약 ${number}`)){
        number ++ // '복용약 3' 처럼 뒤의 숫자가 같은 저장명이있으면 번호를 1씩 올려서 
        // 저장명 옆에 표시될 숫자를 결정할때까지 반복함
      }
      recordName = `복용약 ${number}`
    }
  

    // 표시에 필요한 필드만 복사합니다. 불러오기에서는 ID로 최신 약 정보를 요청합니다.
    const nextNumber = records.value.reduce((number, record) => {
      const match = /^복용약 (\d+)$/.exec(record.name)
      return match ? Math.max(number, Number(match[1]) + 1) : number
    }, 1)
    const now = new Date()
    const record = {
      id: `${now.getTime()}-${sequence++}`,
      name: name.trim() || `복용약 ${nextNumber}`,
      savedAt: now.toISOString(),
      medicines: medicines.map(({ id, name, ingredient }) => ({ id, name, ingredient })),
    }
    updateRecords([record, ...records.value])
    return 'added' // resultView.vue화면으로 이어짐
  }


  function removeRecord(id) {
    updateRecords(records.value.filter(record => record.id !== id))
  }
  return { records, memoryOnly, addRecord, removeRecord }
})
