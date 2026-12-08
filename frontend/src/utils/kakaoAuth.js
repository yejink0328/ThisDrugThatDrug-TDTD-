const REQUEST_KEY = 'tdtd:kakao-auth-request'
const MAX_AGE_MS = 10 * 60 * 1000

export function startKakaoLogin() {
  const clientId =
    import.meta.env.VITE_KAKAO_REST_API_KEY?.trim()

  const redirectUri =
    import.meta.env.VITE_KAKAO_REDIRECT_URI?.trim()

  if (!clientId || !redirectUri) {
    throw new Error(
      '카카오 환경변수를 설정하고 서버를 다시 실행해 주세요.',
    )
  }

  if (new URL(redirectUri).origin !== window.location.origin) {
    throw new Error(
      '등록한 콜백 주소와 현재 접속 주소를 확인해 주세요.',
    )
  }

  const state = crypto.randomUUID() 
//   <!-- 예측하기 어려운 임의의 문자열 만듦-->요청과 응답을 연결


//요청 정보 저장(카카오 사이트 다녀오는 동안 데이터 임시 저장)
  sessionStorage.setItem(
    REQUEST_KEY,
    JSON.stringify({
      state,
      createdAt: Date.now(),
    }),
  )
  //카카오로 이동

  const params = new URLSearchParams({
    response_type: 'code', //인가 코드 요청
    client_id: clientId,    //우리 카카오 앱 식별값
    redirect_uri: redirectUri,     //처리 후 돌아올 주소
    state,  //이번 요청의 확인값
  })

  //카카오로 이동하는 주소
  window.location.assign(
    `https://kauth.kakao.com/oauth/authorize?${params.toString()}`,
  )
}

export function consumeKakaoState(returnedState) {
//응답 확인-> 아까 임시 저장한 요청 정보를 꺼내고, 제거함(재사용 않도록)
  const raw = sessionStorage.getItem(REQUEST_KEY)
  sessionStorage.removeItem(REQUEST_KEY)

  if (!raw || !returnedState) return false

  try {
    const request = JSON.parse(raw)     //JSON.stringify의 반대. 문자열을 객체로 돌려놈
    const age = Date.now() - request.createdAt  //요청 후 시간이 얼마나 지났는지 계산

    return (
      request.state === returnedState && //요청값과 응답값이 같고,
      age >= 0 &&   //요청시간이 미래로 되어있지 않은지 확인
      age <= MAX_AGE_MS //최대로 설정한 10분 전에 응답을 받았는지 확인
    )
  } catch {
    return false
  }
}