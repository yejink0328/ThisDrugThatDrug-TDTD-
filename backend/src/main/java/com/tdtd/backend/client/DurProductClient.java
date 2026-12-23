package com.tdtd.backend.client;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/** 식약처 DUR 품목정보 API의 제품 조회(getDurPrdlstInfoList03). 약을 추가할 때 한 번 호출한다. */
@Component
public class DurProductClient {

    private static final String SERVICE = "DURPrdlstInfoService03";
    private static final String OP = "getDurPrdlstInfoList03";

    private final DataGoKrApi api;

    public DurProductClient(DataGoKrApi api) {
        this.api = api;
    }

    public boolean hasKey() {
        return api.hasKey();
    }

    /** 품목코드(ITEM_SEQ)로 정확히 일치하는 제품 행. 없으면 빈 목록. */
    public List<Map<String, String>> findBySeq(String itemSeq) {
        return api.fetchPage(SERVICE, OP, Map.of("itemSeq", itemSeq), 1, 10).items().stream()
            .filter(r -> itemSeq.equals(r.get("ITEM_SEQ")))
            .toList();
    }

    /** 조건 없이 전체 목록의 한 페이지(전체 적재용). */
    public DataGoKrApi.ApiPage fetchAllPage(int pageNo, int numOfRows) {
        return api.fetchPage(SERVICE, OP, Map.of(), pageNo, numOfRows);
    }

    /** 이름으로 찾기(시작 목록 후보를 확인할 때 쓴다). */
    public DataGoKrApi.ApiPage searchByName(String itemName, int numOfRows) {
        return api.fetchPage(SERVICE, OP, Map.of("itemName", itemName), 1, numOfRows);
    }
}