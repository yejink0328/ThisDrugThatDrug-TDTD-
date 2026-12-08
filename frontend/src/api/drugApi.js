import { SAMPLE_DRUGS } from '@/data/sampleDrugs'
import { checkInteractions } from '@/utils/check'
import { client } from './client'
import { toDrug } from './mappers'

const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'
const searchCache = new Map() // 같은 검색어는 다시 요청하지 않음

// 샘플 데이터로 검색 (한도 아낄 때, API가 안 될 때)
async function searchMock(keyword) {
  await wait()

  const query = keyword.toLowerCase()
  return SAMPLE_DRUGS.filter(
    drug =>
      drug.name.toLowerCase().includes(query) ||
      drug.ingredient.toLowerCase().includes(query),
  ).slice(0, 8)
}

// 약 이름으로 검색합니다. (최대 8개)
export async function searchDrugs(keyword) {
  const query = keyword.trim()
  if (!query) return []

  if (USE_MOCK) return searchMock(query)
  if (searchCache.has(query)) return searchCache.get(query)

  const { data } = await client.get('/getDrbEasyDrugList', {
    params: {
      serviceKey: import.meta.env.VITE_DATA_GO_KR_KEY,
      itemName: query,
      type: 'json',
      pageNo: 1,
      numOfRows: 8,
    },
  })

  // 성공이 아니거나 JSON이 아닌 응답(XML 에러 등)이면 실패로 처리
  if (data?.header?.resultCode !== '00') {
    throw new Error(data?.header?.resultMsg ?? '약 검색에 실패했어요.')
  }

  const items = data.body?.items
  const drugs = Array.isArray(items) ? items.map(toDrug) : []

  searchCache.set(query, drugs)
  return drugs
}

// 저장된 id 목록으로 약 정보를 가져옵니다. (저장 목록 불러오기, 상세 표시용)
export async function getDrugsByIds(ids) {
  await wait()

  return ids
    .map(id => SAMPLE_DRUGS.find(drug => drug.id === id))
    .filter(Boolean)
}

// 복용 중인 약들과 후보약의 병용 판정 결과를 가져옵니다.
export async function checkCombination(currentMeds, candidate) {
  await wait()

  return checkInteractions(currentMeds, candidate)
}