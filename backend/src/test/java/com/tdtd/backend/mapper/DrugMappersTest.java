package com.tdtd.backend.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백
class DrugMappersTest {

    @Autowired DrugMapper drugs;
    @Autowired DrugIngredientMapper drugIngredients;
    @Autowired IngredientMapper ingredients;

    @Test
    void 약을_넣고_이름으로_검색한다() {
        drugs.upsert("TEST-1", "가상타이레놀정");
        drugs.upsert("TEST-2", "어린이가상타이레놀산");
        drugs.upsert("TEST-3", "전혀다른약");

        var found = drugs.search("가상타이", 10);
        assertThat(found).extracting("itemSeq").containsExactly("TEST-1", "TEST-2"); // 시작하는 약이 먼저
        assertThat(drugs.search("%", 10)).isEmpty();                                  // 특수문자는 그냥 글자
        assertThat(drugs.search("가상타이", 1)).hasSize(1);                             // limit 적용

        drugs.upsert("TEST-1", "이름바뀜");                                              // 같은 키: 이름 갱신
        assertThat(drugs.findByItemSeq("TEST-1").itemName()).isEqualTo("이름바뀜");
    }

    @Test
    void 성분_코드가_있으면_DICT_없으면_UNMAPPED로_저장된다() {
        ingredients.upsert("TEST_A", "가상성분A");
        drugs.upsert("TEST-1", "가상복합제");
        drugIngredients.insert("TEST-1", "가상성분A", "TEST_A");
        drugIngredients.insert("TEST-1", "사전에없는성분", null);

        var list = drugIngredients.findByItemSeq("TEST-1");
        assertThat(list).hasSize(2);
        assertThat(list.get(0).matchType()).isEqualTo("DICT");
        assertThat(list.get(0).ingredientCode()).isEqualTo("TEST_A");
        assertThat(list.get(1).matchType()).isEqualTo("UNMAPPED");
        assertThat(list.get(1).ingredientCode()).isNull();
        assertThat(drugIngredients.countUnmapped()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void 다시_적재하면_성분이_교체되고_없는_코드는_거부된다() {
        drugs.upsert("TEST-1", "가상약");
        drugIngredients.insert("TEST-1", "옛성분", null);
        drugIngredients.deleteByItemSeq("TEST-1");
        drugIngredients.insert("TEST-1", "새성분", null);
        assertThat(drugIngredients.findByItemSeq("TEST-1")).extracting("ingredientName").containsExactly("새성분");

        // ingredient 에 없는 코드는 FK 때문에 들어가지 않는다
        assertThatThrownBy(() -> drugIngredients.insert("TEST-1", "유령성분", "TEST_NONE"))
            .isInstanceOf(DataAccessException.class);
    }
}