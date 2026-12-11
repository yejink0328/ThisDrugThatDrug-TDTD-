package com.tdtd.backend.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tdtd.backend.drug.ProductParser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DurProductClientTest {

    @Autowired DurProductClient client;

    @Test
    void 품목코드로_한_제품을_찾고_성분을_읽는다() {
        assumeTrue(client.hasKey(), "datagokr.service-key 가 없어 건너뜀");
        var rows = client.findBySeq("202106092");

        assertThat(rows).hasSize(1);
        var info = ProductParser.parse(rows.get(0));
        System.out.println("품목 = " + info);
        assertThat(info.itemName()).contains("타이레놀");
        assertThat(info.ingredientNames()).contains("아세트아미노펜");
    }

    @Test
    void 이름으로_검색한다() {
        assumeTrue(client.hasKey(), "datagokr.service-key 가 없어 건너뜀");
        var page = client.searchByName("타이레놀", 5);

        System.out.println("타이레놀 검색 totalCount = " + page.totalCount());
        assertThat(page.totalCount()).isGreaterThan(0);
        assertThat(page.items()).isNotEmpty();
    }
}