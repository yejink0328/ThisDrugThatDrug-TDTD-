# 이약저약 백엔드 배포용 Dockerfile (Spring Boot 4 / JDK 17)
# 호스팅 서비스(Railway 등)가 이 파일을 읽고 서버에서 직접 빌드·실행한다.
# 비밀 값(DB 비밀번호, 카카오·GMS 키)은 여기에 쓰지 않고 호스팅의 환경 변수로 넣는다.

# 1단계: 빌드 (JDK 17 + Maven)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -B -DskipTests package

# 2단계: 실행 (JRE 17만 담아 가볍게)
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

# DB 스키마(테이블 생성 SQL). 서버 시작 때 환경 변수로 켜면 이 파일로 테이블을 만든다. (SPRING_SQL_INIT_* 변수)
COPY sql/dur_schema_mysql_v4.sql /app/schema.sql

# 작은 서버(메모리 512MB)에서도 뜨도록 자바 메모리를 제한한다. 환경 변수 JAVA_OPTS 로 바꿀 수 있다.
ENV JAVA_OPTS="-Xmx320m -Xss512k -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Dfile.encoding=UTF-8"

EXPOSE 8080
# 호스팅이 정해 주는 PORT 를 쓰고, 없으면 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Dserver.port=${PORT:-8080} -jar app.jar"]
