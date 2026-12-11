package com.tdtd.backend.client;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

/** 식약처 DUR 성분정보 API(병용금기, 효능군중복). 적재 배치에서만 쓴다. */
@Component
public class DurIngredientClient {

    public static final String CONTRA_OP = "getUsjntTabooInfoList02";    // 병용금기
    public static final String EFFICACY_OP = "getEfcyDplctInfoList02";  // 효능군중복

    private static final String SERVICE = "DURIrdntInfoService03";

    private final DataGoKrApi api;

    public DurIngredientClient(DataGoKrApi api) {
        this.api = api;
    }

    public boolean hasKey() {
        return api.hasKey();
    }

    public DataGoKrApi.ApiPage fetchPage(String operation, int pageNo, int numOfRows) {
        return api.fetchPage(SERVICE, operation, Map.of(), pageNo, numOfRows);
    }

    public List<Map<String, String>> fetchAll(String operation) throws InterruptedException {
        return api.fetchAll(SERVICE, operation, Map.of());
    }
}