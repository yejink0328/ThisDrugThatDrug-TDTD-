# 협업 규칙

## 작업 흐름

1. 최신 master에서 작업 브랜치를 만듭니다.
   ```bash
   git switch master
   git pull
   git switch -c feature/작업이름     # 버그 수정은 fix/작업이름
   ```
2. 바꾼 파일만 **이름을 적어서** 올립니다. `git add .`는 쓰지 않습니다.
   ```bash
   git status
   git add 바꾼파일1 바꾼파일2
   git commit -m "feat: 무엇을 했는지"
   git push -u origin feature/작업이름
   ```
3. GitHub에서 master로 PR을 만들고, 확인한 뒤 병합합니다.
4. 병합하면 Railway(백엔드)는 자동으로 다시 배포됩니다. 프론트(Netlify)는 무료 요금제에서 운영 배포마다 크레딧이 들기 때문에, 자동 게시를 꺼 두었다면 배포 화면에서 확인한 뒤 직접 게시합니다.

## 커밋 메시지

| 머리말 | 쓰는 때 |
|---|---|
| `feat:` | 새 기능 |
| `fix:` | 버그 수정 |
| `style:` | 화면 모양, 문구 (동작은 그대로) |
| `test:` | 테스트 추가·수정 |
| `docs:` | 문서 |
| `chore:` | 설정, 파일 이동·삭제 등 기타 |

## 보안 수칙 (공개 저장소)

- 다음 파일과 값은 **절대 커밋하지 않습니다**: `application-local.properties`, `.env`, `.env.local`, `sql/seed/dur_seed.sql`, DB 비밀번호, 공공데이터·카카오·GMS 키.
- 올리기 전에 `git status`로 확인하고, 헷갈리면 `git check-ignore -v 파일이름`으로 무시 대상인지 확인합니다.
- 키는 채팅이나 메신저로 주고받지 않습니다. 배포 서비스의 환경 변수에 각자 직접 넣습니다.
- 카카오 **관리자 키**는 서버에만 둡니다. 프론트 코드나 `VITE_` 변수에 넣지 않습니다.
- 카카오 로그인의 client-id, client-secret, redirect-uri, admin-key는 **같은 카카오 앱**의 값이어야 합니다. 앱마다 회원 번호가 달라, 다른 앱의 관리자 키를 쓰면 탈퇴할 때 연결 해제가 엉뚱하게 처리될 수 있습니다.
- SSL 검증을 끄지 않습니다.
- 오류 메시지와 로그에는 주소·키를 넣지 않고, 사용자가 적은 증상과 질문도 남기지 않습니다.

## 문구 원칙

- DUR에서 걸리는 내용이 없을 때 "문제 없음", "안전해요"라고 쓰지 않습니다. → "DUR 정보에서는 해당되지 않아요"
- 확인하지 못한 경우는 "확인 필요"로 표시하고, 확인하지 못했다고 분명히 씁니다.
- 의사·약사 지시 없는 복용·중단을 권하는 표현을 쓰지 않습니다.
- 화면 용어: **먹고 있는 약**(보라색), **확인할 약**(민트색), **내 약 목록**, **함께 먹을 때 주의사항**

## 프론트 약속

1. 화면 이동은 route 이름으로 합니다: `router.push({ name: 'register' | 'result' | 'history' | 'map' })`
2. 각 화면의 `<h1>`에는 `tabindex="-1"`을 유지합니다. (화면 전환 때 포커스 이동)
3. 서버 호출은 `src/api/`의 함수만 씁니다.
   - 약: `searchDrugs`, `getDrugsByIds`, `checkCombination`, `explainCombination`, `askQuestion` (`drugApi.js`)
   - 로그인: `authApi.js`, 내 약 목록: `savedApi.js`
4. 먹고 있는 약과 확인할 약은 `useMedStore`로만 다룹니다: `addCurrent`, `removeCurrent`, `setCandidate`, `clearCandidate`, `setCurrentMeds`, `reset`
5. 안내 알림은 `useToastStore().show('문구')`를 씁니다.
6. 공통 파일(`App.vue`, `router/`, `main.js`, `assets/styles/`, `components/common/`, `stores/`, `api/`)을 고칠 때는 먼저 팀에 알립니다.

## 담당

| 이름 | 맡은 부분 |
|---|---|
| 김예진 | 약 검색·자동완성, DUR 데이터 적재(성분·품목), 판정, AI 설명·질문(서버), 배포 |
| 전제은 | 카카오 회원 기능, 내 약 목록, 결과 화면, AI 채팅 화면, 주변 약국·병원 지도 |
