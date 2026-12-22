package com.tdtd.backend.drug;

import com.tdtd.backend.client.DurProductClient;
import com.tdtd.backend.drug.DrugCatalogService.DrugView;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * 약 검색. DB에 결과가 없으면 공공데이터 API에서 이름으로 찾아 DB에 넣고 다시 검색한다.
 * 한 번 넣은 약은 DB에 남으므로 다음부터는 API를 부르지 않는다. 판정은 여전히 DB만 쓴다.
 * 같은 검색어는 6시간에 한 번만, 서버 전체로는 시간당 60번까지만 API를 부른다.
 */
@Service
public class DrugAutoLoadService {

    private static final Logger log = LoggerFactory.getLogger(DrugAutoLoadService.class);

    private static final int FETCH = 20;          // API에서 받아 오는 수
    private static final int MAX_ADD = 5;         // 한 번에 DB에 넣는 수
    private static final int HOURLY_LIMIT = 60;
    private static final long KEYWORD_TTL_MS = 6 * 3_600_000L;
    private static final long HOUR_MS = 3_600_000L;
    private static final int TRIED_MAX = 2000;

    private final DrugCatalogService catalog;
    private final DurProductClient client;
    private final DrugLoadService loader;
    private final boolean enabled;

    private final Map<String, Long> tried = new ConcurrentHashMap<>();
    private long windowStart = System.currentTimeMillis();
    private int windowCount = 0;

    public DrugAutoLoadService(DrugCatalogService catalog, DurProductClient client, DrugLoadService loader,
                               @Value("${drugs.auto-load:true}") boolean enabled) {
        this.catalog = catalog;
        this.client = client;
        this.loader = loader;
        this.enabled = enabled;
    }

    public List<DrugView> search(String keyword, int limit) {
        List<DrugView> found = catalog.search(keyword, limit);
        if (!found.isEmpty() || !enabled) {
            return found;
        }
        String k = keyword == null ? "" : keyword.trim();
        // 두 글자 이상, 약 이름에 쓰이는 글자만. (입력 중인 한 글자, 이상한 글은 API로 보내지 않는다)
        if (!k.matches("[0-9A-Za-z가-힣 ()·.\\-]{2,30}") || !client.hasKey()) {
            return found;
        }
        if (!markTried(k) || !allowCall()) {
            return found;
        }
        try {
            int added = importByName(k);
            if (added > 0) {
                log.info("약 자동 불러오기: {}개 추가", added);
                return catalog.search(keyword, limit);
            }
        } catch (RuntimeException e) {
            log.warn("약 자동 불러오기 실패: {}", e.getClass().getSimpleName());   // 키·주소가 섞이지 않게 종류만 남긴다
        }
        return found;
    }

    private int importByName(String keyword) {
        var page = client.searchByName(keyword, FETCH);
        List<ProductParser.ProductInfo> products = page.items().stream()
            .sorted(Comparator.comparingInt(
                (Map<String, String> r) -> r.getOrDefault("ETC_OTC_CODE", "").startsWith("일반") ? 0 : 1))  // 일반의약품 먼저
            .map(ProductParser::parse)
            .filter(ProductParser.ProductInfo::active)
            .filter(p -> p.itemSeq() != null && p.itemSeq().matches("\\d{1,20}"))
            .toList();
        if (products.isEmpty()) {
            return 0;
        }
        Set<String> known = new HashSet<>();
        catalog.findByIds(products.stream().map(ProductParser.ProductInfo::itemSeq).distinct().toList())
            .forEach(d -> known.add(d.id()));
        int added = 0;
        for (var p : products) {
            if (added >= MAX_ADD) {
                break;
            }
            if (known.add(p.itemSeq())) {
                loader.apply(p);
                added++;
            }
        }
        return added;
    }

    private boolean markTried(String keyword) {
        long now = System.currentTimeMillis();
        if (tried.size() >= TRIED_MAX) {
            tried.clear();
        }
        Long last = tried.putIfAbsent(keyword, now);
        if (last == null) {
            return true;
        }
        if (now - last >= KEYWORD_TTL_MS) {
            return tried.replace(keyword, last, now);
        }
        return false;
    }

    private synchronized boolean allowCall() {
        long now = System.currentTimeMillis();
        if (now - windowStart >= HOUR_MS) {
            windowStart = now;
            windowCount = 0;
        }
        if (windowCount >= HOURLY_LIMIT) {
            return false;
        }
        windowCount++;
        return true;
    }
}
