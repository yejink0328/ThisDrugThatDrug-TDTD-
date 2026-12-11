package com.tdtd.backend.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * 식약처 DUR 성분정보 API(병용금기, 효능군중복) 호출.
 * 적재 배치에서만 쓴다. 판정 요청 중에는 호출하지 않는다.
 */
@Component
public class DurIngredientClient {

    public static final String CONTRA_OP = "getUsjntTabooInfoList02";    // 병용금기
    public static final String EFFICACY_OP = "getEfcyDplctInfoList02";  // 효능군중복

    private static final String BASE = "https://apis.data.go.kr/1471000/DURIrdntInfoService03/";
    private static final int PAGE_SIZE = 500;                            // 최대값

    /** totalCount: 전체 건수, items: 이 페이지의 행 (값은 앞뒤 공백을 제거한 문자열). */
    public record ApiPage(int totalCount, List<Map<String, String>> items) {}

    private final String serviceKey;
    private final RestClient restClient;

    public DurIngredientClient(@Value("${datagokr.service-key:}") String serviceKey) {
        this.serviceKey = serviceKey;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean hasKey() {
        return !serviceKey.isBlank();
    }

    /** 한 페이지를 받는다. 오류 응답이면 예외. */
    public ApiPage fetchPage(String operation, int pageNo, int numOfRows) {
        if (!hasKey()) {
            throw new IllegalStateException(
                "datagokr.service-key 가 없습니다. backend/application-local.properties 를 확인하세요.");
        }
        Map<String, Object> root;
        try {
            root = restClient.get()
                .uri(BASE + "{op}?serviceKey={key}&type=json&pageNo={p}&numOfRows={n}",
                     Map.of("op", operation, "key", serviceKey, "p", pageNo, "n", numOfRows))
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(new ParameterizedTypeReference<Map<String, Object>>() {});
        } catch (RestClientException e) {
            // 예외 메시지에는 키가 들어 있는 URL이 포함될 수 있어, 원인 메시지는 버리고 종류만 남긴다.
            throw new IllegalStateException("공공데이터 API 호출 실패(" + operation + "): "
                + e.getClass().getSimpleName());
        }
        return parse(operation, root);
    }

    /** 전체 페이지를 받아 합친다. */
    public List<Map<String, String>> fetchAll(String operation) throws InterruptedException {
        ApiPage first = fetchPage(operation, 1, PAGE_SIZE);
        List<Map<String, String>> all = new ArrayList<>(first.items());
        int pages = (first.totalCount() + PAGE_SIZE - 1) / PAGE_SIZE;
        for (int p = 2; p <= pages; p++) {
            Thread.sleep(300);                                            // 서버에 부담을 주지 않는다
            all.addAll(fetchPage(operation, p, PAGE_SIZE).items());
        }
        if (all.size() != first.totalCount()) {
            throw new IllegalStateException(operation + ": 총 " + first.totalCount()
                + "건인데 받은 행은 " + all.size() + "건입니다.");
        }
        return all;
    }

    // ---- 응답 풀기 -------------------------------------------------

    @SuppressWarnings("unchecked")
    private static ApiPage parse(String operation, Map<String, Object> root) {
        if (root == null || !(root.get("header") instanceof Map<?, ?> header)
                || !(root.get("body") instanceof Map<?, ?> body)) {
            throw new IllegalStateException(operation + ": 예상하지 못한 응답 형식입니다.");
        }
        String code = text(header.get("resultCode"));
        if (!"00".equals(code)) {
            throw new IllegalStateException(operation + ": API 오류 " + code + " " + text(header.get("resultMsg")));
        }
        int total = Integer.parseInt(text(body.get("totalCount")));
        List<Map<String, String>> items = new ArrayList<>();
        if (body.get("items") instanceof List<?> list) {                  // 결과가 없으면 빈 문자열이 올 수 있음
            for (Object o : list) {
                Map<String, Object> row = (Map<String, Object>) o;
                if (row.get("item") instanceof Map<?, ?> inner) {          // {"item": {...}} 로 감싸져 있음
                    row = (Map<String, Object>) inner;
                }
                Map<String, String> clean = new LinkedHashMap<>();
                row.forEach((k, v) -> clean.put(k, v == null ? null : text(v)));
                items.add(clean);
            }
        }
        return new ApiPage(total, items);
    }

    private static String text(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}