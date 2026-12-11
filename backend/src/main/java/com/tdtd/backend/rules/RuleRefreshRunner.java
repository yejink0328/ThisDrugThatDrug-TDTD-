package com.tdtd.backend.rules;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 실행할 때 --rules.refresh=true 를 주면 규칙을 새로 적재한다. 옵션이 없으면 만들어지지 않는다.
 * 사용: ./mvnw spring-boot:run -Dspring-boot.run.arguments="--rules.refresh=true --spring.main.web-application-type=none"
 */
@Component
@ConditionalOnProperty(name = "rules.refresh", havingValue = "true")
public class RuleRefreshRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RuleRefreshRunner.class);

    private final RuleLoadService service;

    public RuleRefreshRunner(RuleLoadService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        var report = service.refresh();
        log.info("=== 규칙 적재 결과 ===");
        log.info("성분 {}개 / 표기 {}개 / 병용금기 쌍 {}개 / 효능군 {}개",
                 report.ingredientCount(), report.aliasCount(),
                 report.contraPairCount(), report.efficacyCount());
        log.info("사전에서 뺀 모호한 이름 {}개: {}", report.ambiguousNames().size(), report.ambiguousNames());
        log.info("DB에 다른 코드로 있어 건너뛴 이름 {}개: {}", report.conflictNames().size(), report.conflictNames());
    }
}