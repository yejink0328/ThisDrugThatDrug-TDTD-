package com.tdtd.backend.drug;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 실행할 때 --drugs.add=품목코드,품목코드 를 주면 그 약들을 추가한다. 옵션이 없으면 만들어지지 않는다.
 * 사용: ./mvnw spring-boot:run -Dspring-boot.run.arguments="--drugs.add=202106092 --spring.main.web-application-type=none"
 */
@Component
@ConditionalOnProperty(name = "drugs.add")
public class DrugAddRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DrugAddRunner.class);

    private final DrugLoadService service;
    private final String itemSeqs;

    public DrugAddRunner(DrugLoadService service, @Value("${drugs.add}") String itemSeqs) {
        this.service = service;
        this.itemSeqs = itemSeqs;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String[] seqs = Arrays.stream(itemSeqs.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                              .toArray(String[]::new);
        int unmapped = 0;
        for (String seq : seqs) {
            var r = service.add(seq);
            log.info("[{}] {} {}", r.status(), r.itemSeq(), r.itemName() == null ? "" : r.itemName());
            for (var ing : r.ingredients()) {
                if (ing.mapped()) {
                    log.info("      {} -> {}", ing.name(), ing.code());
                } else {
                    unmapped++;
                    log.warn("      {} -> (코드 없음, UNMAPPED)", ing.name());
                }
            }
            Thread.sleep(300);                                      // 서버에 부담을 주지 않는다
        }
        log.info("=== 약 추가 완료: {}개 처리, 코드를 못 찾은 성분 {}개 ===", seqs.length, unmapped);
    }
}