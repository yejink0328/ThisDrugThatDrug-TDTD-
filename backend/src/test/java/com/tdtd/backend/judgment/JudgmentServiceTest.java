package com.tdtd.backend.judgment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.tdtd.backend.mapper.ContraindicationMapper;
import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import com.tdtd.backend.mapper.EfficacyGroupMapper;
import com.tdtd.backend.mapper.IngredientMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백
class JudgmentServiceTest {

    @Autowired JudgmentService service;
    @Autowired IngredientMapper ingredients;
    @Autowired ContraindicationMapper contras;
    @Autowired EfficacyGroupMapper groups;
    @Autowired DrugMapper drugs;
    @Autowired DrugIngredientMapper drugIngredients;

    private void drug(String seq, String name, String... codeAndNamePairs) {
        drugs.upsert(seq, name);
        for (int i = 0; i < codeAndNamePairs.length; i += 2) {
            drugIngredients.insert(seq, codeAndNamePairs[i + 1], codeAndNamePairs[i]);
        }
    }

    /**
     * 새 약 N = A + 미등록X
     * E1 = B (A와 병용금기)   E2 = C (A와 같은 효능군)   E3 = A (같은 성분)   E4 = 미등록X (이름만 같음)
     */
    @BeforeEach
    void 상황을_만든다() {
        ingredients.upsert("TEST_A", "가상성분A");
        ingredients.upsert("TEST_B", "가상성분B");
        ingredients.upsert("TEST_C", "가상성분C");
        contras.upsert("TEST_B", "TEST_A", "가상사유", "20240101");
        groups.upsert("TEST_A", "가상효능군", null);
        groups.upsert("TEST_C", "가상효능군", null);

        drug("TEST-N", "가상새약", "TEST_A", "가상성분A", null, "미등록X");
        drug("TEST-E1", "가상기존1", "TEST_B", "가상성분B");
        drug("TEST-E2", "가상기존2", "TEST_C", "가상성분C");
        drug("TEST-E3", "가상기존3", "TEST_A", "가상성분A");
        drug("TEST-E4", "가상기존4", null, "미등록X");
    }

    @Test
    void 약마다_가장_높은_단계를_정하고_높은_순으로_정렬한다() {
        var r = service.check("TEST-N", List.of("TEST-E1", "TEST-E2", "TEST-E3", "TEST-E4", "없는약"));

        assertThat(r.highestLevel()).isEqualTo("dg");
        assertThat(r.pairs()).extracting(p -> p.medicine().id(), p -> p.level()).containsExactly(
            tuple("TEST-E1", "dg"),    // 병용금기
            tuple("TEST-E2", "wn"),    // 효능군 중복
            tuple("TEST-E3", "wn"),    // 같은 성분
            tuple("TEST-E4", "ca"),    // 이름만 같은 성분 + 확인 범위 밖
            tuple("없는약", "ca"));     // 저장 정보에 없는 약
        assertThat(r.unknownIds()).containsExactly("없는약");

        assertThat(r.pairs().get(0).message()).contains("병용금기", "가상사유");
        assertThat(r.pairs().get(0).message()).contains("사유: 가상사유.");   // 사유가 문장으로 끝난다
        assertThat(r.pairs().get(1).message()).contains("가상효능군");
        assertThat(r.pairs().get(2).message()).contains("같은 성분");
        assertThat(r.pairs().get(3).message()).contains("미등록X");
    }

    @Test
    void 근거가_없으면_해당되지_않는다고_알린다() {
        var r = service.check("TEST-E1", List.of("TEST-E2"));   // B와 C: 금기도, 같은 성분도, 효능군도 없음

        assertThat(r.highestLevel()).isEqualTo("ok");
        assertThat(r.pairs()).hasSize(1);
        assertThat(r.pairs().get(0).level()).isEqualTo("ok");
        assertThat(r.pairs().get(0).message()).isEqualTo("DUR 정보에서는 해당되지 않아요.");
        assertThat(r.pairs().get(0).findings()).isEmpty();
    }

    @Test
    void 먹는_약이_없거나_새_약이_DB에_없을_때() {
        var empty = service.check("TEST-N", List.of());
        assertThat(empty.highestLevel()).isEqualTo("ok");
        assertThat(empty.pairs()).isEmpty();

        assertThat(service.check("TEST-N", List.of("TEST-N", "TEST-N")).pairs()).isEmpty();   // 자기 자신은 제외

        assertThatThrownBy(() -> service.check("없는새약", List.of("TEST-E1")))
            .isInstanceOf(UnknownDrugException.class);
    }

    @Test
    void 성분_정보가_없는_약은_해당없음이_아니라_확인필요로_알린다() {
        drugs.upsert("TEST-EMPTY", "가상성분없는약");

        var asExisting = service.check("TEST-E1", List.of("TEST-EMPTY"));
        assertThat(asExisting.highestLevel()).isEqualTo("ca");
        assertThat(asExisting.pairs().get(0).findings()).extracting("type").containsExactly("OUT_OF_SCOPE");

        var asNew = service.check("TEST-EMPTY", List.of("TEST-E1"));
        assertThat(asNew.highestLevel()).isEqualTo("ca");
        assertThat(asNew.pairs().get(0).findings().get(0).message()).contains("성분 정보가 제공되지 않는");
    }
}
