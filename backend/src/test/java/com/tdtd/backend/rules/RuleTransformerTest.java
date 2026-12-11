package com.tdtd.backend.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RuleTransformerTest {

    /** row("A", "1", "B", "2") -> {A=1, B=2} */
    private static Map<String, String> row(String... kv) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }

    private static Map<String, String> contra(String c1, String n1, String c2, String n2,
                                              String reason, String date) {
        return row("DEL_YN", "정상", "MIX_TYPE", "단일", "MIXTURE_MIX_TYPE", "단일",
                   "INGR_CODE", c1, "INGR_KOR_NAME", n1,
                   "MIXTURE_INGR_CODE", c2, "MIXTURE_INGR_KOR_NAME", n2,
                   "PROHBT_CONTENT", reason, "NOTIFICATION_DATE", date);
    }

    @Test
    void 병용금기_거르기와_정리() {
        var r1 = contra("D1", " 가 ", "D2", "나", " 사유A ", "20240101");
        r1.put("ORI", "[M1]가/[M2]가염산염/[M9]아세트아미노펜 DC 500/600/");   // 이름 안에 '/'
        r1.put("MIXTURE_ORI", "[M3]나");
        var r2 = contra("D2", "나", "D1", "가", "사유B", "20240101");           // 반대 방향
        var deleted = contra("D3", "삭제됨", "D4", "삭제됨2", "x", "20240101");
        deleted.put("DEL_YN", "삭제");
        var combo = contra("D5", "복합", "D6", "단일", "x", "20240101");
        combo.put("MIX_TYPE", "복합");
        var amb1 = contra("D7", "모호", "D8", "모호", "사유C", "00000000");      // 같은 이름, 다른 코드 + 잘못된 날짜

        var result = RuleTransformer.transform(List.of(r1, r2, deleted, combo, amb1), List.of());

        assertThat(result.ingredients().keySet()).containsExactlyInAnyOrder("D1", "D2", "D7", "D8");
        assertThat(result.ingredients().get("D1")).isEqualTo("가");             // 공백 제거

        // 쌍 3줄: 원래 방향 그대로 (합치기는 DB 쪽)
        assertThat(result.contras()).hasSize(3);
        assertThat(result.contras().get(0).reason()).isEqualTo("사유A");
        assertThat(result.contras().get(2).noticeDate()).isNull();               // 없는 날짜는 null

        // 표기 사전
        assertThat(result.aliases()).contains(
            new RuleTransformer.AliasRow("가염산염", "D1", "M2"),
            new RuleTransformer.AliasRow("아세트아미노펜 DC 500/600", "D1", "M9"),
            new RuleTransformer.AliasRow("가", "D1", "M1"));                       // 원료코드가 채워진다
        assertThat(result.aliases()).extracting("aliasName").doesNotContain("모호");
        assertThat(result.ambiguousNames()).containsExactly("모호");
    }

    @Test
    void 효능군_거르기와_중복_제거() {
        var ok = row("DEL_YN", "정상", "MIX_TYPE", "단일", "INGR_CODE", "D1", "INGR_NAME", "가",
                     "EFFECT_CODE", "해열진통소염제 ", "SERS_NAME", "계열 ");
        var dup = new HashMap<>(ok);
        var deleted = new HashMap<>(ok);
        deleted.put("DEL_YN", "삭제");
        var combo = new HashMap<>(ok);
        combo.put("MIX_TYPE", "복합");
        var noGroup = new HashMap<>(ok);
        noGroup.put("EFFECT_CODE", " ");

        var result = RuleTransformer.transform(List.of(), List.of(ok, dup, deleted, combo, noGroup));

        assertThat(result.efficacies()).containsExactly(
            new RuleTransformer.EfficacyRow("D1", "해열진통소염제", "계열"));
        assertThat(result.ingredients()).containsEntry("D1", "가");               // 효능군 쪽에서도 성분이 생긴다
    }

    @Test
    void 빈_입력이면_빈_결과() {
        var result = RuleTransformer.transform(List.of(), List.of());
        assertThat(result.ingredients()).isEmpty();
        assertThat(result.aliases()).isEmpty();
        assertThat(result.contras()).isEmpty();
        assertThat(result.efficacies()).isEmpty();
    }
}