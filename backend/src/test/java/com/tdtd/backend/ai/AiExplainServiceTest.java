package com.tdtd.backend.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.tdtd.backend.drug.DrugCatalogService.DrugView;
import com.tdtd.backend.judgment.CheckResult;
import com.tdtd.backend.judgment.CheckResult.Finding;
import com.tdtd.backend.judgment.CheckResult.Medicine;
import com.tdtd.backend.judgment.CheckResult.PairResult;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** AI에게 주는 사실 정리만 확인한다. (네트워크·DB를 쓰지 않는다) */
class AiExplainServiceTest {

    private static final Map<String, DrugView> NAMES = Map.of(
        "199500043", new DrugView("199500043", "케토라신정", List.of("케토롤락")),
        "197700120", new DrugView("197700120", "부루펜정200밀리그램", List.of("이부프로펜")));

    @Test
    void 약_이름_성분_단계_근거가_담긴다() {
        var finding = new Finding("CONTRAINDICATION", "dg",
            "병용금기예요 (케토롤락 + 이부프로펜). 사유: 위장관 출혈.",
            "케토롤락", "이부프로펜", "위장관 출혈", null, null, null);
        var pair = new PairResult(new Medicine("197700120"), "dg", finding.message(), List.of(finding));
        var result = new CheckResult("dg", List.of(pair), List.of());

        String facts = AiExplainService.buildFacts("199500043", result, NAMES);

        assertThat(facts).contains("케토라신정", "성분: 케토롤락", "부루펜정200밀리그램",
            "전체 판정 단계: 위험", "병용금기예요", "위장관 출혈");
    }

    @Test
    void 이름을_모르는_약과_확인하지_못한_약을_표시한다() {
        var pair = new PairResult(new Medicine("999"), "ok", "DUR 정보에서는 해당되지 않아요.", List.of());
        var result = new CheckResult("ok", List.of(pair), List.of("111"));

        String facts = AiExplainService.buildFacts("199500043", result, NAMES);

        assertThat(facts).contains("알 수 없는 약", "해당 없음", "확인하지 못한 약이 1개");
    }

    @Test
    void 규칙에_금지_표현과_안내_원칙이_들어_있다() {
        assertThat(AiExplainService.INSTRUCTIONS).contains("문제없다", "의사나 약사", "DUR 정보에서는 해당되지 않아요");
    }

    @Test
    void 증상은_이용자_상황_칸에_갇히고_위험_신호를_표시한다() {
        String plain = SymptomGuard.block(SymptomGuard.clean("  허리가 아파서\n 처방약 먹는 중인데 두통이 계속돼요 "));
        assertThat(plain).contains("[이용자 상황]", "<<<\n허리가 아파서 처방약 먹는 중인데 두통이 계속돼요\n>>>").doesNotContain("[주의 신호]");

        assertThat(SymptomGuard.signal("검은 변이 나와요")).isEqualTo(SymptomGuard.Signal.URGENT);
        assertThat(SymptomGuard.signal("숨 쉬기 힘들어요")).isEqualTo(SymptomGuard.Signal.URGENT);
        assertThat(SymptomGuard.signal("두통이 계속돼요")).isEqualTo(SymptomGuard.Signal.NONE);
        assertThat(SymptomGuard.block("가슴이 답답해요")).contains("[주의 신호]");
        assertThat(SymptomGuard.clean(null)).isEmpty();
        assertThat(SymptomGuard.block("")).isEmpty();
    }
}
