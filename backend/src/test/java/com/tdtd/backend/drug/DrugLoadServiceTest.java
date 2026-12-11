package com.tdtd.backend.drug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import com.tdtd.backend.mapper.IngredientAliasMapper;
import com.tdtd.backend.mapper.IngredientMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백
class DrugLoadServiceTest {

    @Autowired DrugLoadService service;
    @Autowired IngredientMapper ingredients;
    @Autowired IngredientAliasMapper aliases;
    @Autowired DrugMapper drugs;
    @Autowired DrugIngredientMapper drugIngredients;

    @Test
    void 성분을_사전으로_연결하고_다시_추가하면_교체한다() {
        ingredients.upsert("TEST_A", "가상성분A");
        aliases.upsert("가상성분A", "TEST_A", null);

        var first = service.apply(new ProductParser.ProductInfo(
            "TEST-1", "가상약", true, List.of("가상성분A", "사전에없는성분")));

        assertThat(first.status()).isEqualTo(DrugLoadService.Status.ADDED);
        assertThat(first.ingredients()).extracting("code").containsExactly("TEST_A", null);
        assertThat(drugs.findByItemSeq("TEST-1").itemName()).isEqualTo("가상약");
        assertThat(drugIngredients.findByItemSeq("TEST-1")).extracting("matchType")
            .containsExactly("DICT", "UNMAPPED");

        var second = service.apply(new ProductParser.ProductInfo(
            "TEST-1", "가상약(변경)", true, List.of("가상성분A")));

        assertThat(second.status()).isEqualTo(DrugLoadService.Status.REFRESHED);
        assertThat(drugs.findByItemSeq("TEST-1").itemName()).isEqualTo("가상약(변경)");
        assertThat(drugIngredients.findByItemSeq("TEST-1")).hasSize(1);          // 성분이 교체됨
    }

    @Test
    void 숫자가_아닌_품목코드는_API를_부르기_전에_거부한다() {
        assertThatThrownBy(() -> service.add("abc")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.add("1' OR '1'='1")).isInstanceOf(IllegalArgumentException.class);
    }
}