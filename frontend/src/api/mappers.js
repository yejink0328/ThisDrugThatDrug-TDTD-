// API 응답 항목 → 화면에서 쓰는 약 모양
export function toDrug(item) {
  return {
    id: item.itemSeq, // 문자열 (예: "202106092")
    name: item.itemName,
    company: item.entpName,
  }
}