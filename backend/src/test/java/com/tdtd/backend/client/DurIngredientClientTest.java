package com.tdtd.backend.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DurIngredientClientTest {

    @Autowired DurIngredientClient client;

    @Test
    void 병용금기_첫_페이지를_읽는다() {
        assumeTrue(client.hasKey(), "datagokr.service-key 가 없어 건너뜀");
        var page = client.fetchPage(DurIngredientClient.CONTRA_OP, 1, 3);

        System.out.println("병용금기 totalCount = " + page.totalCount());
        assertThat(page.totalCount()).isGreaterThan(1000);        // 지난번 1,839건
        assertThat(page.items()).hasSize(3);
        assertThat(page.items().get(0)).containsKeys("INGR_CODE", "MIXTURE_INGR_CODE", "DEL_YN");
    }

    @Test
    void 효능군중복_첫_페이지를_읽는다() {
        assumeTrue(client.hasKey(), "datagokr.service-key 가 없어 건너뜀");
        var page = client.fetchPage(DurIngredientClient.EFFICACY_OP, 1, 3);

        System.out.println("효능군중복 totalCount = " + page.totalCount());
        assertThat(page.totalCount()).isGreaterThan(300);         // 지난번 430건
        assertThat(page.items()).hasSize(3);
        assertThat(page.items().get(0)).containsKeys("INGR_CODE", "DEL_YN");
    }
}