package com.tdtd.backend.drug;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ProductParserTest {

    @Test
    void 성분명만_뽑고_중복은_제거한다() {
        assertThat(ProductParser.ingredientNames(
            "아세트아미노펜,,500,밀리그램,USP,/카페인무수물,,50,밀리그램,,/아세트아미노펜,,10,밀리그램,,"))
            .containsExactly("아세트아미노펜", "카페인무수물");
    }

    @Test
    void 비어_있거나_쉼표가_없어도_안전하다() {
        assertThat(ProductParser.ingredientNames("")).isEmpty();
        assertThat(ProductParser.ingredientNames(" / ")).isEmpty();
        assertThat(ProductParser.ingredientNames("이부프로펜")).containsExactly("이부프로펜");
    }

    @Test
    void 한_행을_해석하고_정상_여부를_판단한다() {
        Map<String, String> row = new HashMap<>();
        row.put("ITEM_SEQ", " 202106092 ");
        row.put("ITEM_NAME", "타이레놀정500밀리그람(아세트아미노펜)");
        row.put("MATERIAL_NAME", "아세트아미노펜,,500,밀리그램,USP,");
        row.put("CANCEL_NAME", "정상");

        var info = ProductParser.parse(row);
        assertThat(info.itemSeq()).isEqualTo("202106092");
        assertThat(info.active()).isTrue();
        assertThat(info.ingredientNames()).containsExactly("아세트아미노펜");

        row.put("CANCEL_NAME", "취하");
        assertThat(ProductParser.parse(row).active()).isFalse();
        row.remove("CANCEL_NAME");
        assertThat(ProductParser.parse(row).active()).isFalse();                // 모르면 정상으로 보지 않는다
    }
}