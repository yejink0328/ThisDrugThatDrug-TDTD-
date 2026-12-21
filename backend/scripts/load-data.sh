#!/bin/bash
# DUR 규칙과 시작 약 목록을 내 DB에 적재한다. 여러 번 실행해도 된다.
# 사용: backend 폴더에서  ./scripts/load-data.sh
# 필요: backend/application-local.properties 에 DB 정보와 datagokr.service-key
set -e
cd "$(dirname "$0")/.."

WEB="--spring.main.web-application-type=none"

# 시작 약 목록 (품목코드). 약을 늘릴 때는 아래에 코드를 추가한다.
DRUGS="202106092,197900277,197700120,200109769,200710782,197500016,200108429,196800036,201503959,200610765,196000011,200905692,200500044,200502107,200610660,200401015,200410090,199302187,202601555,202001453,199500043,200003111,198801052,201106366,199300273,200402472"

echo "== 1/2 규칙 적재 =="
./mvnw spring-boot:run -Dspring-boot.run.arguments="--rules.refresh=true $WEB"

echo "== 2/2 약 적재 =="
./mvnw spring-boot:run -Dspring-boot.run.arguments="--drugs.add=$DRUGS $WEB"

echo "완료"
