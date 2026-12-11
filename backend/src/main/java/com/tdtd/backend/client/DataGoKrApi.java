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

/** 공공데이터포털(식약처 1471000) JSON API 호출의 공통 부분. 인증키는 이 클래스만 안다. */
@Component
public class DataGoKrApi {

    private static final String BASE = "https://apis.data.go.kr/1471000/";
    public static final int MAX_PAGE_SIZE = 500;

    /** totalCount: 전체 건수, items: 이 페이지의 행 (값은 앞뒤 공백을 제거한 문자열). */
    public record ApiPage(int totalCount, List<Map<String, String>> items) {}

    private final String serviceKey;
    private final RestClient restClient;

    public DataGoKrApi(@Value("${datagokr.service-key:}") String serviceKey) {
        this.serviceKey = serviceKey;
        var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        var factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public boolean hasKey() {
        return !serviceKey.isBlank();
    }

    /** 한 페이지를 받는다. params 는 API별 추가 조건(예: itemName). 오류 응답이면 예외. */
    public ApiPage fetchPage(String service, String operation, Map<String, String> params,
                             int pageNo, int numOfRows) {
        if (!hasKey()) {
            throw new IllegalStateException(
                "datagokr.service-key 가 없습니다. backend/application-local.properties 를 확인하세요.");
        }
        Map<String, Object> vars = new LinkedHashMap<>();
        vars.put("svc", service);
        vars.put("op", operation);
        vars.put("key", serviceKey);
        vars.put("p", pageNo);
        vars.put("n", numOfRows);
        StringBuilder url = new StringBuilder(BASE)
            .append("{svc}/{op}?serviceKey={key}&type=json&pageNo={p}&numOfRows={n}");
        int i = 0;
        for (Map.Entry<String, String> e : params.entrySet()) {   // 조건 이름은 코드 상수, 값은 인코딩된다
            String v = "v" + i++;
            url.append('&').append(e.getKey()).append("={").append(v).append('}');
            vars.put(v, e.getValue());
        }

        Map<String, Object> root;
        try {
            root = restClient.get()
                .uri(url.toString(), vars)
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
    public List<Map<String, String>> fetchAll(String service, String operation, Map<String, String> params)
            throws InterruptedException {
        ApiPage first = fetchPage(service, operation, params, 1, MAX_PAGE_SIZE);
        List<Map<String, String>> all = new ArrayList<>(first.items());
        int pages = (first.totalCount() + MAX_PAGE_SIZE - 1) / MAX_PAGE_SIZE;
        for (int p = 2; p <= pages; p++) {
            Thread.sleep(300);                                            // 서버에 부담을 주지 않는다
            all.addAll(fetchPage(service, operation, params, p, MAX_PAGE_SIZE).items());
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