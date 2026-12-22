// 증상 글에서 약을 더하기보다 진료가 먼저 필요할 수 있는 표현을 찾습니다.
// 서버(SymptomGuard.java)의 목록과 같게 유지해요. 약사 검수 전 목록이라 발표 뒤 보완이 필요해요.
const URGENT_WORDS = [
  '피를토', '토혈', '혈변', '검은변', '피가섞', '피가나',
  '가슴통증', '가슴이아프', '가슴이답답', '숨이차', '숨쉬기힘', '숨쉬기가힘', '호흡곤란',
  '의식이없', '의식을잃', '기절', '실신', '경련', '마비', '말이어눌',
  '심한복통', '배가너무아프', '배가찢어', '극심한',
  '두드러기', '입술이붓', '얼굴이붓', '목이붓', '앞이안보',
]
const MENTAL_WORDS = ['죽고싶', '자살', '자해', '한꺼번에많이먹', '약을모아']

// 반환값: 'mental' | 'urgent' | null
export function findRedFlag(text) {
  const compact = (text ?? '').replace(/\s+/g, '')
  if (!compact) return null
  if (MENTAL_WORDS.some(word => compact.includes(word))) return 'mental'
  if (URGENT_WORDS.some(word => compact.includes(word))) return 'urgent'
  return null
}
