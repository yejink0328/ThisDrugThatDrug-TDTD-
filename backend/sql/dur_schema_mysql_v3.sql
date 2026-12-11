-- =====================================================
-- DUR 병용금기 / 효능군 중복 / 성분 중복 확인 서비스 (MySQL 8.0.16+)  v3
-- 테이블 6개: drug, ingredient, ingredient_alias, drug_ingredient,
--             ingredient_efficacy_group, contraindication
--
-- 설계 원칙
--  * 규칙(병용금기 1,839행, 효능군 430행)은 성분정보 API에서 "통째로" 적재한다.
--    (규칙이 한 방향으로만 들어 있어서 성분 일부만 받으면 누락이 생김)
--  * 약은 일부만 적재하고 늘려 간다. 약을 추가할 때는 품목조회 1번 호출 + 성분명 -> 코드 매핑만 하면 된다.
--  * 성분 동일성의 기준은 이름이 아니라 DUR 성분코드.
--
-- v2 대비 바뀐 점
--  1) drug_efficacy_group(약 단위) -> ingredient_efficacy_group(성분 단위): 약마다 API 호출이 필요 없음
--  2) contraindication: dur_seq 삭제 (성분정보 API 병용금기에는 DUR_SEQ가 없음), 성분 쌍이 유일키
--  3) drug_ingredient.match_type: DUR_ROW 삭제 (약 단위 DUR 행을 더 이상 조회하지 않음)
--  4) ingredient_alias.material_code 추가 (원료 M코드, 추적용)
--  5) 규칙 전체(1,839행)를 받아 확인한 내용 반영
--     - 같은 성분 쌍의 사유가 다르면 ' / ' 로 이어 붙임 (3쌍 확인)
--     - 여러 코드로 풀리는 표기(펜타미딘, 디발프로엑스나트륨)는 사전에 넣지 않음
--     - 텍스트 값은 모두 앞뒤 공백 제거 (효능군 세부 계열에 끝 공백이 있는 값 확인)
--
-- ※ CHECK 제약은 8.0.16 이상에서만 실제로 동작합니다
-- ※ 재실행하려면 먼저 DROP DATABASE dur_service; (데이터가 모두 삭제됩니다)
-- =====================================================

CREATE DATABASE IF NOT EXISTS dur_service
  DEFAULT CHARACTER SET utf8mb4;
USE dur_service;

-- 1. DDL ---------------------------------------------------

-- 검색에 나오는 약 = 적재가 끝난 약 (한 트랜잭션으로 묶고 마지막에 커밋)
CREATE TABLE drug (
  item_seq   VARCHAR(20)  NOT NULL COMMENT '품목기준코드 (ITEM_SEQ)',
  item_name  VARCHAR(200) NOT NULL COMMENT '품목명 (ITEM_NAME)',
  synced_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '적재 완료 시각',
  PRIMARY KEY (item_seq),
  KEY idx_drug_name (item_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분 마스터: DUR 성분코드가 성분의 동일성 기준
CREATE TABLE ingredient (
  ingredient_code  VARCHAR(20)  NOT NULL COMMENT 'DUR 성분코드 (INGR_CODE, 예: D000762)',
  name_kor         VARCHAR(200) NOT NULL COMMENT '대표 성분명',
  PRIMARY KEY (ingredient_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분명 표기 사전: 같은 성분의 다른 표기(염 종류, 제형 등)를 하나의 코드로 모음
-- 수집원: 성분정보 API 응답의 ORI / MIXTURE_ORI / ORI_INGR ("[M040353]아세트아미노펜/[M082309]...")
--         단일(MIX_TYPE) 행에서만 수집한다. 복합제 행에는 구성 성분 표기가 섞여 있어 한 이름이 여러 코드로 잡힘.
-- source: DUR = API에서 수집, MANUAL = 사람이 확인해 추가
CREATE TABLE ingredient_alias (
  alias_name       VARCHAR(200) NOT NULL COMMENT '성분명 표기',
  ingredient_code  VARCHAR(20)  NOT NULL,
  material_code    VARCHAR(20)  NULL     COMMENT '원료 M코드 (예: M040353), 추적용',
  source           VARCHAR(10)  NOT NULL DEFAULT 'DUR',
  PRIMARY KEY (alias_name),
  KEY idx_alias_code (ingredient_code),
  KEY idx_alias_material (material_code),
  CONSTRAINT fk_alias_ing FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_alias_source CHECK (source IN ('DUR', 'MANUAL'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 약의 성분 (이름은 품목조회 MATERIAL_NAME 기준, 약 안에서 중복 제거)
-- match_type: DICT     = 성분명을 사전(ingredient_alias)에서 찾아 코드를 얻음
--             UNMAPPED = 코드를 찾지 못함 (ingredient_code NULL, 사람이 검토할 대상)
CREATE TABLE drug_ingredient (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  item_seq         VARCHAR(20)  NOT NULL,
  ingredient_name  VARCHAR(200) NOT NULL,
  ingredient_code  VARCHAR(20)  NULL,
  match_type       VARCHAR(10)  NOT NULL DEFAULT 'UNMAPPED',
  PRIMARY KEY (id),
  UNIQUE KEY uq_di (item_seq, ingredient_name),
  KEY idx_di_code (ingredient_code),
  KEY idx_di_name (ingredient_name),
  CONSTRAINT fk_di_drug FOREIGN KEY (item_seq) REFERENCES drug (item_seq),
  CONSTRAINT fk_di_ing  FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_di_match CHECK (match_type IN ('DICT', 'UNMAPPED')),
  CONSTRAINT chk_di_code  CHECK ((match_type = 'UNMAPPED') = (ingredient_code IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 성분별 효능군 (성분정보 효능군중복 API: EFFECT_CODE 필드에 효능군 이름이 들어 있음)
CREATE TABLE ingredient_efficacy_group (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  ingredient_code  VARCHAR(20)  NOT NULL,
  group_name       VARCHAR(100) NOT NULL COMMENT '효능군명 (EFFECT_CODE 필드의 값)',
  series_name      VARCHAR(100) NULL     COMMENT '세부 계열 (SERS_NAME, 화면 문구용)',
  PRIMARY KEY (id),
  UNIQUE KEY uq_ieg (ingredient_code, group_name),
  KEY idx_ieg_group (group_name),
  CONSTRAINT fk_ieg_ing FOREIGN KEY (ingredient_code) REFERENCES ingredient (ingredient_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 병용금기: 성분 쌍 한 줄. 규칙이 한 방향으로만 들어 있으므로 (a <= b)로 정렬해 합친다.
CREATE TABLE contraindication (
  id            BIGINT      NOT NULL AUTO_INCREMENT,
  ingredient_a  VARCHAR(20) NOT NULL COMMENT '항상 ingredient_b 이하인 코드',
  ingredient_b  VARCHAR(20) NOT NULL,
  reason        TEXT        NULL     COMMENT 'PROHBT_CONTENT (금기 사유)',
  notice_date   DATE        NULL     COMMENT 'NOTIFICATION_DATE',
  PRIMARY KEY (id),
  UNIQUE KEY uq_contra (ingredient_a, ingredient_b),
  CONSTRAINT fk_contra_a FOREIGN KEY (ingredient_a) REFERENCES ingredient (ingredient_code),
  CONSTRAINT fk_contra_b FOREIGN KEY (ingredient_b) REFERENCES ingredient (ingredient_code),
  CONSTRAINT chk_contra_order CHECK (ingredient_a <= ingredient_b)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 2. 적재 규칙과 SQL 템플릿 (? 는 애플리케이션에서 바인딩하는 값) ----
--
-- [A. 규칙 갱신 - 통째로 교체. 약 목록과 무관하게 가끔(예: 주 1회) 실행]
--  (1) 성분정보 병용금기 getUsjntTabooInfoList02 를 numOfRows=500 으로 전체 페이지 수집 (약 4페이지)
--      성분정보 효능군중복 getEfcyDplctInfoList02 도 전체 수집 (약 1페이지)
--      ※ 항목이 {"item": {...}} 로 감싸져 있으니 풀어서 사용
--  (2) 걸러내기
--      - DEL_YN = '정상' 인 행만
--      - 병용금기: MIX_TYPE 과 MIXTURE_MIX_TYPE 이 모두 '단일' 인 행만 (복합제 규칙은 해석이 확정되지 않음)
--      - 효능군: MIX_TYPE = '단일' 인 행만
--  (3) ingredient / ingredient_alias 채우기
--      - 코드와 이름: INGR_CODE+INGR_KOR_NAME, MIXTURE_INGR_CODE+MIXTURE_INGR_KOR_NAME, (효능군) INGR_CODE+INGR_NAME
--      - 별칭: ORI / MIXTURE_ORI / ORI_INGR 를 정규식 \[(M\d+)\]([^\[]*) 로 파싱 (이름 뒤의 '/' 제거)
--        ※ '/' 로 자르면 안 됨: 이름 안에 '/' 가 있음 (예: '아세트아미노펜 DC 500/600')
--      - 같은 이름이 여러 코드로 풀리면 사전에 넣지 않고 검토 목록에 남긴다 (그 이름의 성분은 UNMAPPED)
--      - 모든 텍스트 값은 앞뒤 공백을 제거한 뒤 저장 (예: 'CCB:Dihydro pyridines ')
--  (4) 한 트랜잭션에서 contraindication, ingredient_efficacy_group 을 DELETE 후 다시 INSERT
--      (삭제된 규칙이 자연스럽게 사라지고, 데이터가 작아 통째 교체가 가장 단순)
--  (5) 같은 쌍은 한 줄로 합친다. (확인: 한 방향으로만 저장된 쌍이 대부분이고, 사유가 다른 쌍도 3개 있음)
--      사유가 서로 다르면 ' / ' 로 이어 붙인다. 아래 INSERT 의 ON DUPLICATE KEY UPDATE 가 이 일을 한다.
--
-- INSERT INTO ingredient (ingredient_code, name_kor) VALUES (?, ?)
--   ON DUPLICATE KEY UPDATE ingredient_code = ingredient_code;      -- 대표명은 처음 값을 유지
-- INSERT INTO ingredient_alias (alias_name, ingredient_code, material_code, source) VALUES (?, ?, ?, 'DUR')
--   ON DUPLICATE KEY UPDATE alias_name = alias_name;
-- -- 충돌 점검 (결과가 있으면 같은 이름이 다른 코드): 
-- SELECT ingredient_code FROM ingredient_alias WHERE alias_name = ? AND ingredient_code <> ?;
--
-- DELETE FROM contraindication;
-- INSERT INTO contraindication (ingredient_a, ingredient_b, reason, notice_date)
-- VALUES (LEAST(?, ?), GREATEST(?, ?), ?, STR_TO_DATE(?, '%Y%m%d'))     -- NOTIFICATION_DATE '20090303'
--   ON DUPLICATE KEY UPDATE reason = IF(reason IS NULL, VALUES(reason),
--     IF(VALUES(reason) IS NULL OR INSTR(reason, VALUES(reason)) > 0, reason,
--        CONCAT(reason, ' / ', VALUES(reason))));                         -- 같은 쌍: 다른 사유는 이어 붙임
--
-- DELETE FROM ingredient_efficacy_group;
-- INSERT INTO ingredient_efficacy_group (ingredient_code, group_name, series_name) VALUES (?, ?, ?)
--   ON DUPLICATE KEY UPDATE series_name = VALUES(series_name);
--
-- [B. 약 추가 - 증분. 한 약당 품목조회(getDurPrdlstInfoList03) 1번 호출]
--  (1) ITEM_SEQ, ITEM_NAME, MATERIAL_NAME 를 읽는다. (CANCEL_NAME 이 '정상'이 아닌 약은 제외)
--  (2) MATERIAL_NAME 은 '/' 로 성분을 나누고, 각 성분에서 첫 번째 ',' 앞 이름만 쓴다. 중복 제거.
--      (예: '아세트아미노펜,,500,밀리그램,USP,/카페인무수물,,...' -> 아세트아미노펜, 카페인무수물)
--      MATERIAL_NAME 이 비어 있으면 성분 없이 적재하고 5-2 로 점검한다.
--  (3) 각 성분명(앞뒤 공백 제거)으로 사전을 조회: 있으면 DICT, 없으면 코드 NULL / UNMAPPED
--        SELECT ingredient_code FROM ingredient_alias WHERE alias_name = ?;
--      ※ 염 표기를 자동으로 잘라 내지 않는다. 같은 성분이라고 확인된 표기만 MANUAL 로 추가한다.
--  (4) 한 트랜잭션: drug -> drug_ingredient 순서로 넣고 마지막에 COMMIT
--
-- INSERT INTO drug (item_seq, item_name) VALUES (?, ?)
--   ON DUPLICATE KEY UPDATE item_name = VALUES(item_name), synced_at = CURRENT_TIMESTAMP;
-- INSERT INTO drug_ingredient (item_seq, ingredient_name, ingredient_code, match_type) VALUES (?, ?, ?, ?)
--   ON DUPLICATE KEY UPDATE ingredient_code = VALUES(ingredient_code), match_type = VALUES(match_type);
--
-- [C. 사전에 별칭을 추가한 뒤 UNMAPPED 성분을 다시 매핑]
-- UPDATE drug_ingredient di
-- JOIN ingredient_alias a ON a.alias_name = di.ingredient_name
-- SET di.ingredient_code = a.ingredient_code, di.match_type = 'DICT'
-- WHERE di.match_type = 'UNMAPPED';

-- 3. 테스트용 샘플 데이터 -----------------------------------------
-- 실제 값: 품목코드/품목명, 성분코드 (D000147 아세트아미노펜, D000363 이부프로펜,
--          D000982 나프록센, D000762 이트라코나졸, D000027 심바스타틴)
-- 가상 값: TEST- / TEST_ 로 시작하는 코드 (실제 값으로 교체하거나 삭제하세요)

INSERT INTO ingredient (ingredient_code, name_kor) VALUES
  ('D000147',    '아세트아미노펜'),
  ('D000363',    '이부프로펜'),
  ('D000982',    '나프록센'),
  ('D000762',    '이트라코나졸'),
  ('D000027',    '심바스타틴'),
  ('TEST_ALPRA', '알프라졸람(가상코드)'),
  ('TEST_KETO',  '케토롤락(가상코드)'),
  ('TEST_ING',   '가상성분'),
  ('TEST_CAFF',  '카페인무수물(가상코드)');

INSERT INTO ingredient_alias (alias_name, ingredient_code, material_code, source) VALUES
  ('아세트아미노펜',           'D000147',    'M040353', 'DUR'),
  ('아세트아미노펜제피세립',   'D000147',    'M082309', 'DUR'),
  ('이부프로펜',               'D000363',    NULL,      'DUR'),
  ('나프록센',                 'D000982',    NULL,      'DUR'),
  ('이트라코나졸',             'D000762',    NULL,      'DUR'),
  ('이트라코나졸고체분산체',   'D000762',    NULL,      'DUR'),
  ('심바스타틴',               'D000027',    'M089710', 'DUR'),
  ('알프라졸람(가상코드)',     'TEST_ALPRA', NULL,      'MANUAL'),
  ('케토롤락(가상코드)',       'TEST_KETO',  NULL,      'MANUAL'),
  ('가상성분',                 'TEST_ING',   NULL,      'MANUAL');

INSERT INTO drug (item_seq, item_name) VALUES
  ('202106092',    '타이레놀정500밀리그람(아세트아미노펜)'),
  ('197900277',    '게보린정(수출명:돌로린정)'),
  ('196800036',    '판콜에이내복액'),
  ('197700120',    '부루펜정200밀리그램(이부프로펜)'),
  ('200109769',    '애드빌정(이부프로펜)'),
  ('200710782',    '탁센연질캡슐(나프록센)'),
  ('197500016',    '낙센정(나프록센)'),
  ('200000913',    '코니트라캡슐(이트라코나졸)(수출용)'),
  ('200402472',    '심바란정(심바스타틴)'),
  ('TEST-ALPRA-1', '가상알프라졸람정'),
  ('TEST-COMBO-1', '가상복합제(심바스타틴+가상성분)'),
  ('TEST-KETO-1',  '가상케토롤락정');

INSERT INTO drug_ingredient (item_seq, ingredient_name, ingredient_code, match_type) VALUES
  ('202106092',    '아세트아미노펜',       'D000147',    'DICT'),
  ('197900277',    '아세트아미노펜',       'D000147',    'DICT'),      -- 복합제도 사전으로 성분 코드를 얻음
  ('197900277',    '카페인무수물',         NULL,         'UNMAPPED'),
  ('197900277',    '이소프로필안티피린',   NULL,         'UNMAPPED'),
  ('196800036',    '아세트아미노펜',       'D000147',    'DICT'),
  ('196800036',    '구아이페네신',         NULL,         'UNMAPPED'),
  ('196800036',    '카페인무수물',         NULL,         'UNMAPPED'),
  ('197700120',    '이부프로펜',           'D000363',    'DICT'),
  ('200109769',    '이부프로펜',           'D000363',    'DICT'),
  ('200710782',    '나프록센',             'D000982',    'DICT'),
  ('197500016',    '나프록센',             'D000982',    'DICT'),
  ('200000913',    '이트라코나졸',         'D000762',    'DICT'),
  ('200402472',    '심바스타틴',           'D000027',    'DICT'),
  ('TEST-ALPRA-1', '알프라졸람(가상코드)', 'TEST_ALPRA', 'DICT'),
  ('TEST-COMBO-1', '심바스타틴',           'D000027',    'DICT'),
  ('TEST-COMBO-1', '가상성분',             'TEST_ING',   'DICT'),
  ('TEST-KETO-1',  '케토롤락(가상코드)',   'TEST_KETO',  'DICT');

INSERT INTO ingredient_efficacy_group (ingredient_code, group_name, series_name) VALUES
  ('D000147', '해열진통소염제', '아닐리드계 해열진통제'),
  ('D000363', '해열진통소염제', '비스테로이드성 소염제'),
  ('D000982', '해열진통소염제', NULL);

INSERT INTO contraindication (ingredient_a, ingredient_b, reason, notice_date) VALUES
  (LEAST('D000762', 'D000027'),    GREATEST('D000762', 'D000027'),    '횡문근융해증',                 STR_TO_DATE('20090303', '%Y%m%d')),
  (LEAST('D000762', 'TEST_ALPRA'), GREATEST('D000762', 'TEST_ALPRA'), '(테스트용 사유)',              STR_TO_DATE('20240101', '%Y%m%d')),
  (LEAST('D000363', 'TEST_KETO'),  GREATEST('D000363', 'TEST_KETO'),  '(테스트용 사유: 케토롤락 병용)', STR_TO_DATE('20240101', '%Y%m%d'));

-- 4. 조회 쿼리 ---------------------------------------------------
-- 애플리케이션에서는 IN (...) 목록의 값을 ? 바인딩으로 처리하세요 (기존 약 최대 15개 + 새 약 1개)
-- 아래 값은 테스트용 리터럴입니다.

-- 4-1. 병용금기: 기존 약 성분 x 새 약 성분의 모든 조합 중 금기 목록에 있는 것만
--      새 약 = '200000913'(코니트라, 이트라코나졸)
--      기존 약 = 심바란정, 가상알프라졸람정, 가상복합제, 타이레놀정
SELECT DISTINCT
  ed.item_name        AS existing_drug,
  ei.ingredient_name  AS existing_ingredient,
  ni.ingredient_name  AS new_ingredient,
  c.reason
FROM drug_ingredient ni
JOIN drug_ingredient ei
  ON ei.item_seq IN ('200402472', 'TEST-ALPRA-1', 'TEST-COMBO-1', '202106092')
 AND ei.item_seq <> ni.item_seq
JOIN contraindication c
  ON c.ingredient_a = LEAST(ei.ingredient_code, ni.ingredient_code)
 AND c.ingredient_b = GREATEST(ei.ingredient_code, ni.ingredient_code)
JOIN drug ed
  ON ed.item_seq = ei.item_seq
WHERE ni.item_seq = '200000913'
  AND ni.ingredient_code IS NOT NULL
  AND ei.ingredient_code IS NOT NULL;
-- 기대 결과 3행: 심바란정 / 가상알프라졸람정 / 가상복합제(심바스타틴)

-- 4-1b. 새 약 = 'TEST-KETO-1'(가상 케토롤락), 기존 약 = 부루펜, 애드빌, 탁센
--       (결과 화면의 "위험" 시연 확인용: 실제 케토롤락 제품으로 바꾸면 그대로 사용 가능)
SELECT DISTINCT
  ed.item_name AS existing_drug, c.reason
FROM drug_ingredient ni
JOIN drug_ingredient ei
  ON ei.item_seq IN ('197700120', '200109769', '200710782')
JOIN contraindication c
  ON c.ingredient_a = LEAST(ei.ingredient_code, ni.ingredient_code)
 AND c.ingredient_b = GREATEST(ei.ingredient_code, ni.ingredient_code)
JOIN drug ed
  ON ed.item_seq = ei.item_seq
WHERE ni.item_seq = 'TEST-KETO-1'
  AND ni.ingredient_code IS NOT NULL
  AND ei.ingredient_code IS NOT NULL;
-- 기대 결과 2행: 부루펜정 / 애드빌정

-- 4-2. 효능군 중복: 새 약과 "다른 성분"이면서 같은 효능군에 속한 기존 약
--      (같은 성분은 4-3 의 성분 중복으로 보여 주므로 여기서는 제외해 이중 표시를 막음)
--      새 약 = '200710782'(탁센), 기존 약 = 부루펜, 코니트라, 타이레놀, 낙센
SELECT DISTINCT
  ed.item_name  AS existing_drug,
  ng.group_name,
  eg.series_name AS existing_series,
  ng.series_name AS new_series
FROM drug_ingredient ni
JOIN ingredient_efficacy_group ng
  ON ng.ingredient_code = ni.ingredient_code
JOIN ingredient_efficacy_group eg
  ON eg.group_name = ng.group_name
JOIN drug_ingredient ei
  ON ei.ingredient_code = eg.ingredient_code
 AND ei.item_seq IN ('197700120', '200000913', '202106092', '197500016')
 AND ei.item_seq <> ni.item_seq
 AND ei.ingredient_code <> ni.ingredient_code
JOIN drug ed
  ON ed.item_seq = ei.item_seq
WHERE ni.item_seq = '200710782';
-- 기대 결과 2행: 부루펜정 / 타이레놀정 (낙센은 같은 성분이라 제외, 코니트라는 효능군 없음)

-- 4-3. 동일 성분 중복
--      코드가 같으면 CODE (염·표기 차이 흡수), 한쪽이라도 코드를 못 찾았으면 이름이 같은 경우만 NAME
--      새 약 = '197900277'(게보린), 기존 약 = 타이레놀, 판콜에이, 부루펜
SELECT ed.item_name AS existing_drug,
       ni.ingredient_name AS new_ingredient,
       ei.ingredient_name AS existing_ingredient,
       'CODE' AS match_basis
FROM drug_ingredient ni
JOIN drug_ingredient ei
  ON ei.ingredient_code = ni.ingredient_code
 AND ei.item_seq IN ('202106092', '196800036', '197700120')
 AND ei.item_seq <> ni.item_seq
JOIN drug ed
  ON ed.item_seq = ei.item_seq
WHERE ni.item_seq = '197900277'
  AND ni.ingredient_code IS NOT NULL
UNION
SELECT ed.item_name, ni.ingredient_name, ei.ingredient_name, 'NAME'
FROM drug_ingredient ni
JOIN drug_ingredient ei
  ON ei.ingredient_name = ni.ingredient_name
 AND (ei.ingredient_code IS NULL OR ni.ingredient_code IS NULL)
 AND ei.item_seq IN ('202106092', '196800036', '197700120')
 AND ei.item_seq <> ni.item_seq
JOIN drug ed
  ON ed.item_seq = ei.item_seq
WHERE ni.item_seq = '197900277';
-- 기대 결과 3행: 타이레놀정(CODE) / 판콜에이내복액 아세트아미노펜(CODE) / 판콜에이내복액 카페인무수물(NAME)
-- 화면 문구: CODE = "같은 성분이 들어 있어요", NAME = "같은 이름의 성분이 들어 있어요(확인 필요)"

-- 4-4. 약 검색 (입력창 자동완성용). 사용자가 입력한 % 와 _ 는 이스케이프해서 넘기세요.
SELECT item_seq, item_name
FROM drug
WHERE item_name LIKE CONCAT('%', '타이레놀', '%')
ORDER BY item_name
LIMIT 20;
-- 기대 결과 1행: 타이레놀정500밀리그람(아세트아미노펜)

-- 5. 적재 품질 점검 쿼리 -----------------------------------------

-- 5-1. 성분 코드를 못 찾은 성분 (사람이 검토해서 ingredient_alias 에 MANUAL 로 추가할 후보)
SELECT ingredient_name, COUNT(*) AS drug_count
FROM drug_ingredient
WHERE match_type = 'UNMAPPED'
GROUP BY ingredient_name
ORDER BY drug_count DESC, ingredient_name;
-- 기대 결과 3종: 카페인무수물(2) / 구아이페네신(1) / 이소프로필안티피린(1)

-- 5-2. 성분 정보가 하나도 없는 약 (품목조회의 성분이 비어 있는 경우 등) -> 화면에 "성분 정보 없음"
SELECT d.item_seq, d.item_name
FROM drug d
LEFT JOIN drug_ingredient di ON di.item_seq = d.item_seq
WHERE di.id IS NULL;
-- 기대 결과 0행 (샘플 데이터에는 해당 없음)

-- 5-3. 일부 성분의 코드를 못 찾은 약 -> 화면에 "일부 성분은 확인하지 못했어요" 안내가 필요한 약
SELECT d.item_seq, d.item_name,
       SUM(di.ingredient_code IS NOT NULL) AS mapped_count,
       COUNT(*)                            AS total_count
FROM drug d
JOIN drug_ingredient di ON di.item_seq = d.item_seq
GROUP BY d.item_seq, d.item_name
HAVING mapped_count < total_count;
-- 기대 결과 2행: 게보린정 (1/3), 판콜에이내복액 (1/3)
