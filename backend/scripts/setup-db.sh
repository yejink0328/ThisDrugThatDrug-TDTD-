#!/bin/bash
# 새 컴퓨터에서 DB를 한 번에 만든다: 스키마 + (있으면) 약·규칙 시드 데이터.
# 사용: backend 폴더에서  ./scripts/setup-db.sh [MySQL 관리자 계정, 기본 root]
#   - 관리자 비밀번호를 한 번 묻는다. (테이블을 만들어야 해서 tdtd_app 이 아니라 관리자 계정을 쓴다)
#   - 시드 파일(sql/seed/dur_seed.sql)이 없으면 스키마만 만든다. 이때는 ./scripts/load-data.sh 로 적재한다.
#   - 시드는 "빈 DB" 기준이다. 이미 데이터가 있는 DB에는 쓰지 않는다.
set -e
cd "$(dirname "$0")/.."

DB_USER="${1:-root}"
SQL="source sql/dur_schema_mysql_v4.sql;"

if [ -f sql/seed/dur_seed.sql ]; then
  SQL="$SQL source sql/seed/dur_seed.sql;"
  echo "스키마와 시드 데이터를 넣습니다."
else
  echo "시드 파일이 없어 스키마만 만듭니다. (데이터는 ./scripts/load-data.sh)"
fi

# 문자셋을 지정해야 윈도우에서도 한글이 깨지지 않는다.
mysql -u "$DB_USER" -p --default-character-set=utf8mb4 -e "$SQL"

echo "완료. 확인: mysql -u $DB_USER -p -e \"USE dur_service; SHOW TABLES;\""
