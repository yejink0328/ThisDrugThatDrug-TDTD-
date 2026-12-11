package com.tdtd.backend.rules;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 성분정보 API 응답 행을 DB에 넣을 모양으로 바꾼다. (외부 호출과 DB를 쓰지 않는다.)
 * 규칙은 dur_schema_mysql_v3.sql 의 "A. 규칙 갱신" 설명을 따른다.
 */
public final class RuleTransformer {

    public record AliasRow(String aliasName, String code, String materialCode) {}
    public record ContraRow(String a, String b, String reason, String noticeDate) {}
    public record EfficacyRow(String code, String groupName, String seriesName) {}

    /**
     * ingredients: 성분코드 -> 대표 성분명
     * aliases: 표기 사전 (한 이름이 한 코드로만 풀리는 것)
     * ambiguousNames: 여러 코드로 풀려 사전에서 뺀 이름 (사람이 검토)
     * contras: 병용금기 행 (원래 방향 그대로. 정렬과 합치기는 DB 쪽 SQL이 한다)
     */
    public record Result(Map<String, String> ingredients,
                         List<AliasRow> aliases,
                         List<String> ambiguousNames,
                         List<ContraRow> contras,
                         List<EfficacyRow> efficacies) {}

    private static final Pattern ORI = Pattern.compile("\\[(M\\d+)\\]([^\\[]*)");

    private RuleTransformer() {}

    public static Result transform(List<Map<String, String>> contraRows,
                                   List<Map<String, String>> efficacyRows) {
        Map<String, String> ingredients = new LinkedHashMap<>();
        Map<String, Map<String, String>> nameCodes = new LinkedHashMap<>();   // 이름 -> (코드 -> 원료코드)
        List<ContraRow> contras = new ArrayList<>();
        List<EfficacyRow> efficacies = new ArrayList<>();
        Map<String, Boolean> seenEfficacy = new LinkedHashMap<>();

        for (Map<String, String> r : contraRows) {
            if (!"정상".equals(get(r, "DEL_YN"))
                    || !"단일".equals(get(r, "MIX_TYPE"))
                    || !"단일".equals(get(r, "MIXTURE_MIX_TYPE"))) {
                continue;
            }
            String c1 = get(r, "INGR_CODE");
            String c2 = get(r, "MIXTURE_INGR_CODE");
            if (c1.isEmpty() || c2.isEmpty()) {
                continue;
            }
            addIngredient(ingredients, nameCodes, c1, get(r, "INGR_KOR_NAME"));
            addIngredient(ingredients, nameCodes, c2, get(r, "MIXTURE_INGR_KOR_NAME"));
            addOri(nameCodes, get(r, "ORI"), c1);
            addOri(nameCodes, get(r, "MIXTURE_ORI"), c2);

            contras.add(new ContraRow(c1, c2, emptyToNull(get(r, "PROHBT_CONTENT")),
                                      validDate(get(r, "NOTIFICATION_DATE"))));
        }

        for (Map<String, String> r : efficacyRows) {
            if (!"정상".equals(get(r, "DEL_YN")) || !"단일".equals(get(r, "MIX_TYPE"))) {
                continue;
            }
            String code = get(r, "INGR_CODE");
            String group = get(r, "EFFECT_CODE");          // 효능군 이름이 이 필드에 들어 있다
            if (code.isEmpty() || group.isEmpty()) {
                continue;
            }
            addIngredient(ingredients, nameCodes, code, get(r, "INGR_NAME"));
            addOri(nameCodes, get(r, "ORI_INGR"), code);

            if (seenEfficacy.putIfAbsent(code + "\u0000" + group, Boolean.TRUE) == null) {
                efficacies.add(new EfficacyRow(code, group, emptyToNull(get(r, "SERS_NAME"))));
            }
        }

        List<AliasRow> aliases = new ArrayList<>();
        List<String> ambiguous = new ArrayList<>();
        nameCodes.forEach((name, codes) -> {
            if (codes.size() == 1) {
                var e = codes.entrySet().iterator().next();
                aliases.add(new AliasRow(name, e.getKey(), emptyToNull(e.getValue())));
            } else {
                ambiguous.add(name);
            }
        });
        ambiguous.sort(String::compareTo);

        return new Result(ingredients, aliases, ambiguous, contras, efficacies);
    }

    // ---- 도우미 -----------------------------------------------------

    private static void addIngredient(Map<String, String> ingredients,
                                      Map<String, Map<String, String>> nameCodes,
                                      String code, String name) {
        ingredients.putIfAbsent(code, name.isEmpty() ? code : name);
        addName(nameCodes, name, code, "");
    }

    /** "[M040353]아세트아미노펜/[M082309]..." 를 풀어 표기를 모은다. ('/' 로 자르지 않는다) */
    private static void addOri(Map<String, Map<String, String>> nameCodes, String ori, String code) {
        Matcher m = ORI.matcher(ori);
        while (m.find()) {
            String name = m.group(2).trim();
            if (name.endsWith("/")) {
                name = name.substring(0, name.length() - 1).trim();
            }
            addName(nameCodes, name, code, m.group(1));
        }
    }

    private static void addName(Map<String, Map<String, String>> nameCodes,
                                String name, String code, String material) {
        if (name.isEmpty()) {
            return;
        }
        // 같은 이름과 코드가 또 나오면, 원료코드가 비어 있던 쪽을 채운다
        nameCodes.computeIfAbsent(name, k -> new LinkedHashMap<>())
                 .merge(code, material, (old, nw) -> old.isEmpty() ? nw : old);
    }

    private static String get(Map<String, String> row, String key) {
        String v = row.get(key);
        return v == null ? "" : v.trim();
    }

    private static String emptyToNull(String s) {
        return s == null || s.isEmpty() ? null : s;
    }

    /** 'yyyyMMdd' 이고 실제로 있는 날짜일 때만 돌려주고, 아니면 null. */
    private static String validDate(String s) {
        if (s.length() != 8) {
            return null;
        }
        try {
            LocalDate.parse(s, DateTimeFormatter.BASIC_ISO_DATE);
            return s;
        } catch (RuntimeException e) {
            return null;
        }
    }
}