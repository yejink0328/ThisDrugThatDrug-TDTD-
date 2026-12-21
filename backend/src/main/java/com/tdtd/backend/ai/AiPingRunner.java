package com.tdtd.backend.ai;

import java.util.List;

import com.tdtd.backend.client.GmsClient;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * GMS 연결 확인용. 한 번 호출해서 답변을 출력한다. DB는 쓰지 않는다.
 * 사용: ./mvnw spring-boot:run -Dspring-boot.run.arguments="--ai.ping=true --spring.main.web-application-type=none"
 */
@Component
@ConditionalOnProperty(name = "ai.ping")
public class AiPingRunner implements ApplicationRunner {

    private final GmsClient gms;

    public AiPingRunner(GmsClient gms) {
        this.gms = gms;
    }

    @Override
    public void run(ApplicationArguments args) {
        String answer = gms.ask(
            "반드시 한국어로, 한 문장으로만 답하세요.",
            List.of(new GmsClient.Message("user", "연결 확인이에요. 짧게 인사해 주세요.")));
        System.out.println("AI 응답: " + answer);
    }
}
