package com.tdtd.backend.drug;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 품목조회 응답 한 행을 우리가 쓰는 모양으로 바꾼다. (외부 호출과 DB를 쓰지 않는다.) */
public final class ProductParser {

    /** active: 허가 상태가 '정상'인 약인지. ingredientNames: 약 안에서 중복을 제거한 성분명. */
    public record ProductInfo(String itemSeq, String itemName, boolean active, List<String> ingredientNames) {}

    private ProductParser() {}

    public static ProductInfo parse(Map<String, String> row) {
        return new ProductInfo(
            get(row, "ITEM_SEQ"),
            get(row, "ITEM_NAME"),
            "정상".equals(get(row, "CANCEL_NAME")),
            ingredientNames(get(row, "MATERIAL_NAME")));
    }

    /** "아세트아미노펜,,500,밀리그램,USP,/카페인무수물,,50,밀리그램,," -> [아세트아미노펜, 카페인무수물] */
    static List<String> ingredientNames(String materialName) {
        Set<String> names = new LinkedHashSet<>();
        for (String part : materialName.split("/")) {
            int comma = part.indexOf(',');
            String name = (comma < 0 ? part : part.substring(0, comma)).trim();
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return new ArrayList<>(names);
    }

    private static String get(Map<String, String> row, String key) {
        String v = row.get(key);
        return v == null ? "" : v.trim();
    }
}