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

// 판정 결과를 AI가 쉬운 말로 풀어 쓴 설명을 가져옵니다.
// AI 호출은 오래 걸릴 수 있어 이 요청만 대기 시간을 늘립니다.
// symptom: 등록 화면에서 적은 증상(선택). 비어 있으면 보내지 않아요.
export async function explainCombination(currentMeds, candidate, symptom = '') {
  if (USE_MOCK) {
    await wait()
    return '백엔드 없이 화면만 보는 중이라 AI 설명을 만들 수 없어요.'
  }

  const { data } = await client.post(
    '/ai/explain',
    {
      newId: candidate.id,
      existingIds: currentMeds.map(drug => drug.id),
      symptom: symptom.trim() || undefined,
    },
    { timeout: 60000 },
  )
  return data.explanation
}

// 판정 결과에 대해 AI에게 질문하고 답을 받아옵니다.
// question 에는 { questionId } (예상 질문) 또는 { question } (직접 쓴 질문) 중 하나만 넣습니다.
// 돌려주는 값: { answer, cached, remaining(오늘 남은 질문 수), limit(하루 한도) }
export async function askQuestion(currentMeds, candidate, { questionId, question }, symptom = '') {
  if (USE_MOCK) {
    await wait()
    return { answer: '백엔드 없이 화면만 보는 중이라 답을 만들 수 없어요.', cached: false, remaining: 2, limit: 3 }
  }

  const { data } = await client.post(
    '/ai/ask',
    {
      newId: candidate.id,
      existingIds: currentMeds.map(drug => drug.id),
      questionId,
      question,
      symptom: symptom.trim() || undefined,
    },
    { timeout: 60000 },
  )
  return data
}