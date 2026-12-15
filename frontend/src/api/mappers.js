// API 응답 항목 → 화면에서 쓰는 약 모양

// 약: 서버 { id, name, ingredients: [...] } → 화면 { id, name, ingredient: '성분·성분' }
// (제조사명은 서버에 저장하지 않으므로 company는 없습니다.)
export function toDrug(item) {
  return {
    id: String(item.id), // 문자열 (예: "202106092")
    name: item.name,
    ingredient: (item.ingredients ?? []).join('·'),
  }
}

// 판정 결과: 서버의 medicine에는 id만 있어서, 화면이 가진 약 정보(currentMeds)에서 이름 등을 붙입니다.
// 화면이 읽는 모양: { highestLevel, pairs: [{ medicine, level, message }] }
export function toCheckResult(response, currentMeds) {
  const byId = new Map(currentMeds.map(drug => [drug.id, drug]))

  return {
    highestLevel: response.highestLevel,
    pairs: (response.pairs ?? []).map(pair => ({
      medicine: byId.get(pair.medicine.id) ?? { id: pair.medicine.id, name: '알 수 없는 약' },
      level: pair.level,
      message: pair.message,
      findings: pair.findings ?? [],
    })),
  }
}