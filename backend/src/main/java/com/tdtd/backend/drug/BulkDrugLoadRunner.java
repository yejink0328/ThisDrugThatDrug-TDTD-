package com.tdtd.backend.drug;

import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * drugs.bulk-load=true 이면 서버가 켜진 뒤 뒤에서 약 전체 적재를 한 번 실행한다. 옵션이 없으면 만들어지지 않는다.
 * 웹 서버는 그대로 동작한다(별도 스레드).
 *
 * Railway: 변수 DRUGS_BULK_LOAD=true 를 넣고 배포 → 로그에서 '약 전체 적재 완료' 확인 → 변수 삭제.
 *   선택: DRUGS_BULK_START_PAGE(이어서 할 시작 페이지), DRUGS_BULK_MAX_PAGES(최대 페이지 수, 0=끝까지),
 *         DRUGS_BULK_PAGE_SIZE(페이지당 행 수, 기본 100)
 * 로컬: ./mvnw spring-boot:run -Dspring-boot.run.arguments="--drugs.bulk-load=true"
 */
@Component
@ConditionalOnProperty(name = "drugs.bulk-load", havingValue = "true")
public class BulkDrugLoadRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BulkDrugLoadRunner.class);

    private final BulkDrugLoadService service;
    private final int pageSize;
    private final int startPage;
    private final int maxPages;
    private final AtomicBoolean started = new AtomicBoolean(false);

    public BulkDrugLoadRunner(BulkDrugLoadService service,
                              @Value("${drugs.bulk-page-size:100}") int pageSize,
                              @Value("${drugs.bulk-start-page:1}") int startPage,
                              @Value("${drugs.bulk-max-pages:0}") int maxPages) {
        this.service = service;
        this.pageSize = pageSize;
        this.startPage = startPage;
        this.maxPages = maxPages;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!started.compareAndSet(false, true)) {
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                service.loadAll(pageSize, startPage, maxPages);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("약 전체 적재가 중단되었습니다.");
            } catch (RuntimeException e) {
                log.warn("약 전체 적재 실패: {}", e.getMessage());
            }
        }, "bulk-drug-load");
        worker.setDaemon(true);
        worker.start();
        log.info("약 전체 적재를 뒤에서 시작했습니다. 진행 상황은 이 로그에 이어서 나옵니다.");
    }
}
