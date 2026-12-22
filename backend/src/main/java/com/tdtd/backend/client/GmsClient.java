package com.tdtd.backend.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** GMS(OpenAI 호환 chat/completions) 호출. 인증키는 이 클래스만 안다. */
@Component
public class GmsClient {

    /** role: "user" 또는 "assistant" */
    public record Message(String role, String content) {}

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final RestClient restClient;

    public GmsClient(
            @Value("${gms.api-key:}") String apiKey,
            @Value("${gms.base-url:https://gms.ssafy.io/gmsapi/api.openai.com/v1}") String baseUrl,
            @Value("${gms.model:gpt-5.5}") String model) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;

        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(60));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean hasKey() {
        return !apiKey.isBlank();
    }

    /** instructions: AI가 지킬 규칙(개발자 지시). conversation: 사용자·AI 대화. 답변 글자만 돌려준다. */
    public String ask(String instructions, List<Message> conversation) {
        if (!hasKey()) {
            throw new IllegalStateException(
                "gms.api-key 가 없습니다. backend/application-local.properties 를 확인하세요.");
        }

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "developer", "content", instructions));
        for (Message m : conversation) {
            messages.add(Map.of("role", m.role(), "content", m.content()));
        }

        Map<?, ?> root;
        try {
            root = restClient.post()
                .uri(baseUrl + "/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("model", model, "messages", messages))
                .retrieve()
                .body(Map.class);
        } catch (RestClientResponseException e) {
            // 응답 본문과 키가 섞일 수 있어 상태 코드만 남긴다.
            throw new IllegalStateException("AI 호출 실패: HTTP " + e.getStatusCode().value());
        } catch (RestClientException e) {
            throw new IllegalStateException("AI 호출 실패: " + e.getClass().getSimpleName());
        }

        if (root != null
                && root.get("choices") instanceof List<?> choices && !choices.isEmpty()
                && choices.get(0) instanceof Map<?, ?> choice
                && choice.get("message") instanceof Map<?, ?> message
                && message.get("content") instanceof String text
                && !text.isBlank()) {
            return text.trim();
        }
        throw new IllegalStateException("AI 응답 형식을 읽지 못했어요.");
    }
}
