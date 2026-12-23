package com.tdtd.backend.drug;

import com.tdtd.backend.client.DataGoKrApi;
import com.tdtd.backend.client.DurProductClient;
import com.tdtd.backend.domain.Drug;
import com.tdtd.backend.mapper.DrugMapper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * DUR 품목정보 API의 전체 목록을 페이지 단위로 받아, 허가 상태가 '정상'인 약을 DB에 넣는다.
 * - 이미 DB에 있는 약은 건너뛴다. 그래서 중간에 멈춰도 다시 실행하면 이어서 채운다.
 * - 한 페이지가 실패하면 3번까지 다시 시도하고, 그래도 안 되면 그 페이지만 기록하고 넘어간다.
 * - 규칙(병용금기 등)은 건드리지 않는다. 성분 코드는 이미 적재된 표기 사전으로 연결한다.
 */
@Service
public class BulkDrugLoadService {

    private static final Logger log = LoggerFactory.getLogger(BulkDrugLoadService.class);

    private static final int RETRIES = 3;

    /** 적재 결과. failedPages: 다시 시도해도 받지 못한 페이지 번호. */
    public record Report(int totalCount, int pages, int added, int skipped, int inactive,
                         int unmappedIngredients, List<Integer> failedPages) {}

    private final DurProductClient client;
    private final DrugMapper drugs;
    private final DrugLoadService loader;
    private long pauseMs = 300;                                   // 페이지 사이 쉬는 시간 (테스트에서 0으로)

    public BulkDrugLoadService(DurProductClient client, DrugMapper drugs, DrugLoadService loader) {
        this.client = client;
        this.drugs = drugs;
        this.loader = loader;
    }

    void setPauseMs(long pauseMs) {
        this.pauseMs = pauseMs;
    }

    /**
     * @param pageSize  한 번에 받을 행 수 (1~DataGoKrApi.MAX_PAGE_SIZE)
     * @param startPage 시작 페이지 (1부터). 이어서 할 때 쓴다.
     * @param maxPages  최대 몇 페이지까지 (0이면 끝까지)
     */
    public Report loadAll(int pageSize, int startPage, int maxPages) throws InterruptedException {
        if (!client.hasKey()) {
            throw new IllegalStateException("공공데이터 인증키가 없어 전체 적재를 할 수 없습니다.");
        }
        int size = Math.max(1, Math.min(pageSize, DataGoKrApi.MAX_PAGE_SIZE));
        int page = Math.max(1, startPage);

        DataGoKrApi.ApiPage first = fetchWithRetry(page, size);
        if (first == null) {
            throw new IllegalStateException("첫 페이지(" + page + ")를 받지 못해 전체 적재를 중단합니다.");
        }
        int total = first.totalCount();
        int lastPage = (total + size - 1) / size;
        if (maxPages > 0) {
            lastPage = Math.min(lastPage, page + maxPages - 1);
        }
        log.info("약 전체 적재 시작: 전체 {}건, {}~{}페이지 (페이지당 {}행)", total, page, lastPage, size);

        int added = 0, skipped = 0, inactive = 0, unmapped = 0, done = 0;
        List<Integer> failed = new ArrayList<>();
        DataGoKrApi.ApiPage current = first;

        for (int p = page; p <= lastPage; p++) {
            if (p != page) {
                Thread.sleep(pauseMs);
                current = fetchWithRetry(p, size);
            }
            if (current == null) {
                failed.add(p);
                continue;
            }
            PageResult r = savePage(current.items());
            added += r.added;
            skipped += r.skipped;
            inactive += r.inactive;
            unmapped += r.unmapped;
            done++;
            if (done % 10 == 0 || p == lastPage) {
                log.info("약 전체 적재 진행: {}/{}페이지, 추가 {}, 이미 있음 {}, 정상 아님 {}",
                         p, lastPage, added, skipped, inactive);
            }
        }
        Report report = new Report(total, done, added, skipped, inactive, unmapped, failed);
        log.info("=== 약 전체 적재 완료: 추가 {}개, 이미 있음 {}개, 정상 아님 {}개, 코드 없는 성분 {}개, 실패한 페이지 {} ===",
                 added, skipped, inactive, unmapped, failed);
        return report;
    }

    private record PageResult(int added, int skipped, int inactive, int unmapped) {}

    /** 한 페이지의 약을 저장한다. 약 하나가 실패해도 나머지는 계속한다. */
    private PageResult savePage(List<Map<String, String>> rows) {
        Map<String, ProductParser.ProductInfo> products = new LinkedHashMap<>();
        int inactive = 0;
        for (Map<String, String> row : rows) {
            var info = ProductParser.parse(row);
            if (info.itemSeq() == null || !info.itemSeq().matches("\\d{1,20}") || info.itemName().isEmpty()) {
                continue;
            }
            if (!info.active()) {
                inactive++;
                continue;
            }
            products.putIfAbsent(info.itemSeq(), info);           // 같은 페이지에 같은 약이 두 번 와도 한 번만
        }
        if (products.isEmpty()) {
            return new PageResult(0, 0, inactive, 0);
        }
        Set<String> known = new HashSet<>();
        for (Drug d : drugs.findByItemSeqs(new ArrayList<>(products.keySet()))) {
            known.add(d.itemSeq());
        }
        int added = 0, unmapped = 0;
        for (var info : products.values()) {
            if (known.contains(info.itemSeq())) {
                continue;
            }
            try {
                var result = loader.apply(info);
                added++;
                unmapped += (int) result.ingredients().stream().filter(i -> !i.mapped()).count();
            } catch (RuntimeException e) {
                log.warn("약 저장 실패: {} ({})", info.itemSeq(), e.getClass().getSimpleName());
            }
        }
        return new PageResult(added, known.size(), inactive, unmapped);
    }

    /** 실패하면 1초, 2초, 4초 쉬고 다시 받는다. 끝내 실패하면 null. */
    private DataGoKrApi.ApiPage fetchWithRetry(int page, int size) throws InterruptedException {
        long wait = 1000;
        for (int attempt = 1; attempt <= RETRIES; attempt++) {
            try {
                return client.fetchAllPage(page, size);
            } catch (RuntimeException e) {
                // 예외 메시지에 주소가 섞이지 않도록 DataGoKrApi가 이미 정리한 메시지만 남긴다
                log.warn("{}페이지 받기 실패 ({}번째): {}", page, attempt, e.getMessage());
                if (attempt < RETRIES) {
                    Thread.sleep(wait);
                    wait *= 2;
                }
            }
        }
        return null;
    }
}
