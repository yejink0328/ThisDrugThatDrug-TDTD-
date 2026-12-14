package com.tdtd.backend.drug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.tdtd.backend.common.BadRequestException;
import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional   // 끝나면 롤백
class DrugCatalogServiceTest {

    @Autowired DrugCatalogService catalog;
    @Autowired DrugMapper drugs;
    @Autowired DrugIngredientMapper drugIngredients;

    @Test
    void 검색은_시작하는_이름이_먼저고_성분을_함께_준다() {
        drugs.upsert("TEST-1", "어린이가상약시럽");
        drugs.upsert("TEST-2", "가상약정");
        drugIngredients.insert("TEST-2", "가상성분", null);

        var found = catalog.search("가상약", 8);
        assertThat(found).extracting("id").containsExactly("TEST-2", "TEST-1");   // 시작하는 쪽이 먼저
        assertThat(found.get(0).ingredients()).containsExactly("가상성분");
        assertThat(found.get(1).ingredients()).isEmpty();
    }

    @Test
    void ID_조회는_요청_순서를_지키고_없는_코드는_뺀다() {
        drugs.upsert("TEST-1", "가상약1");
        drugs.upsert("TEST-2", "가상약2");

        assertThat(catalog.findByIds(List.of("TEST-2", "없는코드", "TEST-1")))
            .extracting("id").containsExactly("TEST-2", "TEST-1");
        assertThat(catalog.findByIds(List.of())).isEmpty();
    }

    @Test
    void 빈_검색어는_빈_목록_너무_긴_검색어는_거부한다() {
        assertThat(catalog.search("  ", 8)).isEmpty();
        assertThat(catalog.search(null, 8)).isEmpty();
        assertThatThrownBy(() -> catalog.search("가".repeat(51), 8)).isInstanceOf(BadRequestException.class);
    }
}