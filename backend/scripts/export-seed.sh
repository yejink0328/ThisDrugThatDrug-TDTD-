#!/bin/bash
# 내 DB의 약·규칙 데이터를 INSERT 문 시드 파일로 내보낸다. (데이터를 바꾼 사람만 실행)
# 사용: backend 폴더에서  ./scripts/export-seed.sh [DB 계정, 기본 tdtd_app]
# 결과: sql/seed/dur_seed.sql  (회원·저장 데이터는 포함하지 않는다)
set -e
cd "$(dirname "$0")/.."
mkdir -p sql/seed

# 부모 테이블이 먼저 오도록 순서를 고정한다.
# --result-file : 윈도우 PowerShell 의 '>' 는 UTF-16 으로 저장해 깨뜨리므로 쓰지 않는다.
# --insert-ignore: 이미 있는 행은 건너뛰어 오류 없이 다시 실행할 수 있다.
mysqldump -u "${1:-tdtd_app}" -p \
  --single-transaction --no-tablespaces \
  --no-create-info --insert-ignore --complete-insert --skip-extended-insert \
  --skip-comments --skip-dump-date --order-by-primary \
  --default-character-set=utf8mb4 \
  --result-file=sql/seed/dur_seed.sql \
  dur_service \
  ingredient drug ingredient_alias drug_ingredient ingredient_efficacy_group contraindication

echo "생성: sql/seed/dur_seed.sql ($(wc -l < sql/seed/dur_seed.sql) 줄)"
echo "비밀번호 등이 들어 있지 않은지 확인하세요: grep -ic password sql/seed/dur_seed.sql  (0 이어야 함)"
