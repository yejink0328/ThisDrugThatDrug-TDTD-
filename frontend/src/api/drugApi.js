import { SAMPLE_DRUGS } from '@/data/sampleDrugs'
import { checkInteractions } from '@/utils/check'
import { client } from './client'
import { toCheckResult, toDrug } from './mappers'

// 백엔드가 꺼져 있을 때 샘플 데이터로 시연하려면 .env.local에 VITE_USE_MOCK=true
const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'
const searchCache = new Map() // 같은 검색어는 다시 요청하지 않음

function wait(ms = 200) {
  return new Promise(resolve => setTimeout(resolve, ms))
}

// 샘플 데이터로 검색 (백엔드 없이 화면만 볼 때)
async function searchMock(keyword) {
  await wait()

  const query = keyword.toLowerCase()
  return SAMPLE_DRUGS.filter(
    drug =>
      drug.name.toLowerCase().includes(query) ||
      drug.ingredient.toLowerCase().includes(query),
  ).slice(0, 8)
}

// 약 이름으로 검색합니다. (서버가 최대 8개를 돌려줍니다.)
export async function searchDrugs(keyword) {
  const query = keyword.trim()
  if (!query) return []

  if (USE_MOCK) return searchMock(query)
  if (searchCache.has(query)) return searchCache.get(query)

  const { data } = await client.get('/drugs/search', { params: { keyword: query } })
  const drugs = Array.isArray(data) ? data.map(toDrug) : []

  searchCache.set(query, drugs)
  return drugs
}

// 저장된 id 목록으로 약 정보를 가져옵니다. (저장 목록 불러오기, 상세 표시용)
// 서버에 없는 약은 결과에서 빠집니다.
export async function getDrugsByIds(ids) {
  if (!ids.length) return []

  if (USE_MOCK) {
    await wait()
    return ids
      .map(id => SAMPLE_DRUGS.find(drug => drug.id === id))
      .filter(Boolean)
  }

  const { data } = await client.get('/drugs', { params: { ids: ids.join(',') } })
  return Array.isArray(data) ? data.map(toDrug) : []
}

// 복용 중인 약들과 후보약의 병용 판정 결과를 가져옵니다.
export async function checkCombination(currentMeds, candidate) {
  if (!currentMeds.length || !candidate) {
    return { highestLevel: 'ok', pairs: [] }
  }

  if (USE_MOCK) {
    await wait()
    return checkInteractions(currentMeds, candidate)
  }

  const { data } = await client.post('/check', {
    newId: candidate.id,
    existingIds: currentMeds.map(drug => drug.id),
  })
  return toCheckResult(data, currentMeds)
}