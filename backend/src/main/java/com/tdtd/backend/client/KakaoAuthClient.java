// 카카오 API 호출코드
package com.tdtd.backend.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class KakaoAuthClient {

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;
    private final String adminKey;
    private final RestClient client;

    public KakaoAuthClient(
            @Value("${kakao.client-id}") String clientId,
            @Value("${kakao.client-secret:}") String clientSecret,
            @Value("${kakao.redirect-uri}") String redirectUri,
            @Value("${kakao.admin-key:}") String adminKey) {

        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        this.adminKey = adminKey;

        var http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(10));

        this.client = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public boolean hasAdminKey() {
        return !adminKey.isBlank();
    }

    public void unlink(Long kakaoId) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("target_id_type", "user_id");
        form.add("target_id", kakaoId.toString());

        Map<?, ?> result;
        try {
            result = client.post()
                    .uri("https://kapi.kakao.com/v1/user/unlink")
                    .header("Authorization", "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException e) {
            // 재시도 시 카카오 연결이 이미 해제된 경우만 통과시킵니다.
            if (e.getStatusCode().value() == 400) {
                var error = e.getResponseBodyAs(Map.class);
                if (error != null && error.get("code") instanceof Number code && code.intValue() == -101) {
                    return;
                }
            }
            throw e;
        }
        if (result == null || !(result.get("id") instanceof Number id) || id.longValue() != kakaoId) {
            throw new IllegalStateException("Unexpected Kakao unlink response");
        }
    }

    // 카카오 로그인 주소 생성
    public String authorizeUrl(String state) {
        return UriComponentsBuilder
                .fromUriString("https://kauth.kakao.com/oauth/authorize")
                .queryParam("response_type", "code")
                .queryParam("client_id", clientId)
                .queryParam("redirect_uri", redirectUri)
                .queryParam("state", state)
                .build()
                .encode()
                .toUriString();
    }

    // 인가 코드로 카카오 회원 번호 조회
    public Long getKakaoId(String code) {
        var form = new LinkedMultiValueMap<String, String>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", clientId);
        form.add("redirect_uri", redirectUri);
        form.add("code", code);

        if (!clientSecret.isBlank()) {
            form.add("client_secret", clientSecret);
        }

        Map<?, ?> token = client.post()
                .uri("https://kauth.kakao.com/oauth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);

        if (token == null
                || !(token.get("access_token") instanceof String accessToken)
                || accessToken.isBlank()) {
            throw new IllegalStateException("토큰 발급 실패");
        }

        Map<?, ?> user = client.get()
                .uri("https://kapi.kakao.com/v2/user/me")
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(Map.class);

        if (user == null || !(user.get("id") instanceof Number id)) {
            throw new IllegalStateException("카카오 회원 조회 실패");
        }

        return id.longValue();
    }
}