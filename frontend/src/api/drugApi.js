import { client } from './client'
import { toCheckResult, toDrug } from './mappers'

// 동일한 검색어에 대한 API 중복 요청 방지
const searchCache = new Map()

// 의약품 검색
export async function searchDrugs(keyword) {
  const query = keyword.trim()

  if (!query) return []

  if (searchCache.has(query)) {
    return searchCache.get(query)
  }

  const { data } = await client.get('/drugs/search', {
    params: { keyword: query },
  })

  const drugs = Array.isArray(data)
    ? data.map(toDrug)
    : []

  searchCache.set(query, drugs)

  return drugs
}

// 저장한 약 조합의 의약품 정보 조회
export async function getDrugsByIds(ids) {
  if (!ids.length) return []

  const { data } = await client.get('/drugs', {
    params: {
      ids: ids.join(','),
    },
  })

  return Array.isArray(data)
    ? data.map(toDrug)
    : []
}

// 현재 복용약과 비교할 약의 병용 주의사항 조회
export async function checkCombination(currentMeds, candidate) {
  if (!currentMeds.length || !candidate) {
    return {
      highestLevel: 'ok',
      pairs: [],
    }
  }

  const { data } = await client.post('/check', {
    newId: candidate.id,
    existingIds: currentMeds.map(drug => drug.id),
  })

  return toCheckResult(data, currentMeds)
}