package com.tdtd.backend.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 테스트가 끝나면 롤백: DB에 남지 않는다
class RuleMappersTest {

    @Autowired IngredientMapper ingredients;
    @Autowired IngredientAliasMapper aliases;
    @Autowired ContraindicationMapper contras;
    @Autowired EfficacyGroupMapper groups;

    @Test
    void 성분과_별칭을_넣고_읽는다() {
        ingredients.upsert("TEST_A", "가상성분A");
        ingredients.upsert("TEST_A", "다른이름");               // 두 번째는 무시되어야 한다
        assertThat(ingredients.findByCode("TEST_A").nameKor()).isEqualTo("가상성분A");

        aliases.upsert("가상성분A염산염", "TEST_A", "M999999");
        assertThat(aliases.findCodeByName("가상성분A염산염")).isEqualTo("TEST_A");
        assertThat(aliases.findCodeByName("없는이름")).isNull();
        assertThat(aliases.findConflictCodes("가상성분A염산염", "TEST_B")).containsExactly("TEST_A");
    }

    @Test
    void 병용금기는_순서와_상관없이_한_줄로_합쳐진다() {
        ingredients.upsert("TEST_A", "가상성분A");
        ingredients.upsert("TEST_B", "가상성분B");

        contras.upsert("TEST_B", "TEST_A", "사유1", "20240101");   // 거꾸로 넣어도
        contras.upsert("TEST_A", "TEST_B", "사유2", null);         // 같은 쌍 + 다른 사유

        var c = contras.findByPair("TEST_B", "TEST_A");
        assertThat(c.ingredientA()).isEqualTo("TEST_A");           // a <= b 로 정렬됨
        assertThat(c.ingredientB()).isEqualTo("TEST_B");
        assertThat(c.reason()).isEqualTo("사유1 / 사유2");
        assertThat(c.noticeDate()).hasToString("2024-01-01");
    }

    @Test
    void 효능군을_넣고_읽는다() {
        ingredients.upsert("TEST_A", "가상성분A");
        groups.upsert("TEST_A", "가상효능군", "가상계열");
        groups.upsert("TEST_A", "가상효능군", "바뀐계열");          // 같은 키: 계열만 갱신

        var list = groups.findByIngredient("TEST_A");
        assertThat(list).hasSize(1);
        assertThat(list.get(0).seriesName()).isEqualTo("바뀐계열");
    }
}