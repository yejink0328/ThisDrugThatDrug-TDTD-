package com.tdtd.backend.drug;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tdtd.backend.client.DataGoKrApi;
import com.tdtd.backend.client.DurProductClient;
import com.tdtd.backend.domain.Drug;
import com.tdtd.backend.mapper.DrugMapper;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** DB와 네트워크 없이 전체 적재의 흐름만 확인한다. */
class BulkDrugLoadServiceTest {

    DurProductClient client = mock(DurProductClient.class);
    DrugMapper drugs = mock(DrugMapper.class);
    DrugLoadService loader = mock(DrugLoadService.class);
    BulkDrugLoadService service;

    static Map<String, String> row(String seq, String name, String cancel, String material) {
        return Map.of("ITEM_SEQ", seq, "ITEM_NAME", name, "CANCEL_NAME", cancel, "MATERIAL_NAME", material);
    }

    @BeforeEach
    void setUp() {
        service = new BulkDrugLoadService(client, drugs, loader);
        service.setPauseMs(0);
        when(client.hasKey()).thenReturn(true);
        when(loader.apply(any())).thenAnswer(inv -> {
            ProductParser.ProductInfo p = inv.getArgument(0);
            return new DrugLoadService.AddResult(DrugLoadService.Status.ADDED, p.itemSeq(), p.itemName(),
                List.of(new DrugLoadService.IngredientResult("성분", null)));
        });
    }

    @Test
    void 정상_약만_넣고_이미_있는_약은_건너뛴다() throws Exception {
        when(client.fetchAllPage(1, 2)).thenReturn(new DataGoKrApi.ApiPage(3, List.of(
            row("100", "가약", "정상", "성분A,,1,mg"),
            row("200", "나약", "취하", "성분B,,1,mg"))));
        when(client.fetchAllPage(2, 2)).thenReturn(new DataGoKrApi.ApiPage(3, List.of(
            row("300", "다약", "정상", "성분C,,1,mg"))));
        when(drugs.findByItemSeqs(List.of("100"))).thenReturn(List.of());
        when(drugs.findByItemSeqs(List.of("300"))).thenReturn(List.of(new Drug("300", "다약")));

        var report = service.loadAll(2, 1, 0);

        assertThat(report.totalCount()).isEqualTo(3);
        assertThat(report.pages()).isEqualTo(2);
        assertThat(report.added()).isEqualTo(1);
        assertThat(report.skipped()).isEqualTo(1);
        assertThat(report.inactive()).isEqualTo(1);
        assertThat(report.unmappedIngredients()).isEqualTo(1);
        assertThat(report.failedPages()).isEmpty();
        verify(loader, times(1)).apply(any());
    }

    @Test
    void 실패한_페이지는_기록하고_다음_페이지를_계속한다() throws Exception {
        when(client.fetchAllPage(1, 1)).thenReturn(new DataGoKrApi.ApiPage(3, List.of(row("1", "가", "정상", "A"))));
        when(client.fetchAllPage(2, 1)).thenThrow(new IllegalStateException("공공데이터 API 호출 실패"));
        when(client.fetchAllPage(3, 1)).thenReturn(new DataGoKrApi.ApiPage(3, List.of(row("3", "다", "정상", "C"))));
        when(drugs.findByItemSeqs(anyList())).thenReturn(List.of());

        var report = service.loadAll(1, 1, 0);

        assertThat(report.failedPages()).containsExactly(2);
        assertThat(report.added()).isEqualTo(2);
        verify(client, times(3)).fetchAllPage(eq(2), anyInt());
    }

    @Test
    void 시작_페이지와_최대_페이지를_지킨다() throws Exception {
        when(client.fetchAllPage(anyInt(), eq(1))).thenReturn(new DataGoKrApi.ApiPage(10, List.of()));

        var report = service.loadAll(1, 4, 2);

        assertThat(report.pages()).isEqualTo(2);
        verify(client).fetchAllPage(4, 1);
        verify(client).fetchAllPage(5, 1);
        verify(client, never()).fetchAllPage(6, 1);
    }

    @Test
    void 키가_없으면_시작하지_않는다() {
        when(client.hasKey()).thenReturn(false);
        assertThatThrownBy(() -> service.loadAll(100, 1, 0)).isInstanceOf(IllegalStateException.class);
    }
}
