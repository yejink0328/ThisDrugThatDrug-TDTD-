package com.tdtd.backend.drug;

import com.tdtd.backend.client.DurProductClient;
import com.tdtd.backend.mapper.IngredientAliasMapper;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 시작 목록 후보를 이름으로 조회해 품목코드와 성분 연결 상태를 출력한다. DB에는 쓰지 않는다(읽기만).
 * 사용: ./mvnw spring-boot:run -Dspring-boot.run.arguments="--drugs.find=게보린,부루펜 --spring.main.web-application-type=none"
 */
@Component
@ConditionalOnProperty(name = "drugs.find")
public class DrugFindRunner implements ApplicationRunner {

    private static final int FETCH = 30;     // 한 키워드당 받아 오는 수
    private static final int SHOW = 4;       // 한 키워드당 보여 주는 수

    private final DurProductClient client;
    private final IngredientAliasMapper aliases;
    private final String names;

    public DrugFindRunner(DurProductClient client, IngredientAliasMapper aliases,
                          @Value("${drugs.find}") String names) {
        this.client = client;
        this.aliases = aliases;
        this.names = names;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        for (String keyword : Arrays.stream(names.split(",")).map(String::trim)
                                    .filter(s -> !s.isEmpty()).toList()) {
            var page = client.searchByName(keyword, FETCH);
            var active = page.items().stream()
                .filter(r -> "정상".equals(r.get("CANCEL_NAME")))
                .sorted(Comparator.comparingInt(
                    r -> r.getOrDefault("ETC_OTC_CODE", "").startsWith("일반") ? 0 : 1))   // 일반의약품 먼저
                .toList();

            System.out.printf("%n■ %s (전체 %d건 중 정상 %d건 확인, %d건 표시)%n",
                              keyword, page.totalCount(), active.size(), Math.min(SHOW, active.size()));
            for (var row : active.stream().limit(SHOW).toList()) {
                var info = ProductParser.parse(row);
                String ingredients = info.ingredientNames().stream()
                    .map(n -> n + "→" + orNone(aliases.findCodeByName(n)))
                    .collect(Collectors.joining(", "));
                System.out.printf("  %s | %s | %s | %s | %s%n",
                    info.itemSeq(), info.itemName(),
                    row.getOrDefault("ETC_OTC_CODE", "?"),
                    info.ingredientNames().size() > 1 ? "복합" : "단일",
                    ingredients.isEmpty() ? "(성분 정보 없음)" : ingredients);
            }
            Thread.sleep(300);                                        // 서버에 부담을 주지 않는다
        }
    }

    private static String orNone(String code) {
        return code == null ? "(없음)" : code;
    }
}
