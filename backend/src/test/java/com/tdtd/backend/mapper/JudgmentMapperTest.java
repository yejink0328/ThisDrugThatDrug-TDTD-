package com.tdtd.backend.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백
class JudgmentMapperTest {

    @Autowired JudgmentMapper judgment;
    @Autowired IngredientMapper ingredients;
    @Autowired ContraindicationMapper contras;
    @Autowired EfficacyGroupMapper groups;
    @Autowired DrugMapper drugs;
    @Autowired DrugIngredientMapper drugIngredients;

    private void drug(String seq, String name, String... codeOrNullAndNamePairs) {
        drugs.upsert(seq, name);
        for (int i = 0; i < codeOrNullAndNamePairs.length; i += 2) {
            drugIngredients.insert(seq, codeOrNullAndNamePairs[i + 1], codeOrNullAndNamePairs[i]);
        }
    }

    /**
     * 새 약 N = A + 미등록X
     * E1 = B (A와 병용금기)        E2 = C (A와 같은 효능군, 다른 성분)
     * E3 = A (같은 성분)           E4 = 미등록X (코드 없음, 이름이 같음)
     */
    @BeforeEach
    void 상황을_만든다() {
        ingredients.upsert("TEST_A", "가상성분A");
        ingredients.upsert("TEST_B", "가상성분B");
        ingredients.upsert("TEST_C", "가상성분C");
        contras.upsert("TEST_B", "TEST_A", "가상사유", "20240101");        // 거꾸로 넣어도 걸려야 한다
        groups.upsert("TEST_A", "가상효능군", null);
        groups.upsert("TEST_C", "가상효능군", null);

        drug("TEST-N", "가상새약", "TEST_A", "가상성분A", null, "미등록X");
        drug("TEST-E1", "가상기존1", "TEST_B", "가상성분B");
        drug("TEST-E2", "가상기존2", "TEST_C", "가상성분C");
        drug("TEST-E3", "가상기존3", "TEST_A", "가상성분A");
        drug("TEST-E4", "가상기존4", null, "미등록X");
    }

    private static final List<String> EXISTING = List.of("TEST-E1", "TEST-E2", "TEST-E3", "TEST-E4");

    @Test
    void 병용금기는_금기_쌍의_기존_약만_잡는다() {
        var hits = judgment.findContraindications("TEST-N", EXISTING);
        assertThat(hits).hasSize(1);
        assertThat(hits.get(0).existingItemSeq()).isEqualTo("TEST-E1");
        assertThat(hits.get(0).reason()).isEqualTo("가상사유");
        assertThat(hits.get(0).newIngredient()).isEqualTo("가상성분A");
        assertThat(hits.get(0).existingIngredient()).isEqualTo("가상성분B");
    }

    @Test
    void 성분_중복과_효능군_중복은_서로_겹치지_않는다() {
        var dups = judgment.findIngredientDuplicates("TEST-N", EXISTING);
        assertThat(dups).extracting("existingItemSeq", "matchBy")
            .containsExactlyInAnyOrder(
                org.assertj.core.groups.Tuple.tuple("TEST-E3", "CODE"),    // 같은 코드
                org.assertj.core.groups.Tuple.tuple("TEST-E4", "NAME"));   // 코드 없음 + 같은 이름

        var eff = judgment.findEfficacyDuplicates("TEST-N", EXISTING);
        assertThat(eff).extracting("existingItemSeq").containsExactly("TEST-E2");   // E3는 같은 성분이라 제외
        assertThat(eff.get(0).groupName()).isEqualTo("가상효능군");
    }

    @Test
    void 확인_못_한_성분과_아는_약을_돌려준다() {
        var unmapped = judgment.findUnmapped(List.of("TEST-N", "TEST-E1", "TEST-E4"));
        assertThat(unmapped).extracting("itemSeq", "ingredientName")
            .containsExactlyInAnyOrder(
                org.assertj.core.groups.Tuple.tuple("TEST-N", "미등록X"),
                org.assertj.core.groups.Tuple.tuple("TEST-E4", "미등록X"));

        assertThat(judgment.findKnownIds(List.of("TEST-N", "없는약"))).containsExactly("TEST-N");
    }
}