package com.tdtd.backend.client;

import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * 식약처 의약품개요정보(e약은요) API. 공급 실적이 있는 일반의약품의 설명서 내용(효능, 사용법, 주의사항, 상호작용, 부작용)을 준다.
 * 전문의약품은 대부분 없다. 공공데이터포털에서 이 API의 활용 신청이 따로 필요하다.
 */
@Component
public class EasyDrugClient {

    static final String SERVICE = "DrbEasyDrugInfoService";
    static final String OPERATION = "getDrbEasyDrugList";

    /** AI에게 넘기기 좋게 다듬은 설명서 (HTML 태그 제거, 항목별 길이 제한) */
    public record Leaflet(String itemSeq, String itemName, String efficacy, String usage, String warning,
                          String caution, String interaction, String sideEffect) {}

    private final DataGoKrApi api;

    public EasyDrugClient(DataGoKrApi api) {
        this.api = api;
    }

    public boolean hasKey() {
        return api.hasKey();
    }

    /** 품목기준코드로 찾는다. e약은요에 없는 약이면 빈 값. API 오류면 예외. */
    public Optional<Leaflet> findByItemSeq(String itemSeq) {
        var page = api.fetchPage(SERVICE, OPERATION, Map.of("itemSeq", itemSeq), 1, 3);
        return page.items().stream()
            .filter(r -> itemSeq.equals(r.get("itemSeq")))
            .findFirst()
            .map(EasyDrugClient::toLeaflet);
    }

    static Leaflet toLeaflet(Map<String, String> r) {
        return new Leaflet(
            r.get("itemSeq"),
            clean(r.get("itemName"), 100),
            clean(r.get("efcyQesitm"), 400),
            clean(r.get("useMethodQesitm"), 400),
            clean(r.get("atpnWarnQesitm"), 500),
            clean(r.get("atpnQesitm"), 700),
            clean(r.get("intrcQesitm"), 500),
            clean(r.get("seQesitm"), 400));
    }

    /** HTML 태그·공백 정리, 너무 길면 자른다. */
    static String clean(String raw, int max) {
        if (raw == null) {
            return "";
        }
        String text = raw.replaceAll("<[^>]*>", " ")
            .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
            .replace("<<<", "").replace(">>>", "")
            .replaceAll("\\s+", " ")
            .trim();
        return text.length() > max ? text.substring(0, max) + "…" : text;
    }
}
