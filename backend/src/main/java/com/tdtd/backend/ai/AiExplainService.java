package com.tdtd.backend.ai;

import com.tdtd.backend.client.GmsClient;
import com.tdtd.backend.drug.DrugCatalogService;
import com.tdtd.backend.drug.DrugCatalogService.DrugView;
import com.tdtd.backend.judgment.CheckResult;
import com.tdtd.backend.judgment.CheckResult.Finding;
import com.tdtd.backend.judgment.CheckResult.PairResult;
import com.tdtd.backend.judgment.JudgmentService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * 판정 결과를 쉬운 말로 풀어 쓴다. 근거는 서버가 DB로 다시 판정한 결과뿐이고,
 * 화면에서 받은 글은 쓰지 않는다. 같은 판정 결과는 저장해 두었다가 다시 쓴다.
 */
@Service
public class AiExplainService {

    private static final Logger log = LoggerFactory.getLogger(AiExplainService.class);

    public record Explanation(String text, boolean cached) {}

    /** AI를 쓸 수 없을 때(연결 실패, 호출 한도). 안쪽 메시지는 서버 로그에만 남긴다. */
    public static class AiUnavailableException extends RuntimeException {
        public AiUnavailableException(String message) {
            super(message);
        }
    }

    static final String INSTRUCTIONS = """
        당신은 '이약저약'이라는 약 병용 확인 서비스의 안내문 작성자입니다.
        아래 사용자 메시지는 식약처 DUR 정보로 이미 판정된 결과입니다.
        이 결과를 의학 지식이 없는 사람이 이해하도록 쉬운 한국어로 설명하세요.

        지켜야 할 규칙
        1. 제공된 확인 결과에 있는 내용만 설명합니다. 판정 단계를 바꾸거나, 결과에 없는 약효·부작용·용량·복용 시간·대체 약을 덧붙이지 않습니다.
        2. 중학생도 이해할 쉬운 말로, "~해요" 체의 짧은 문장을 씁니다. 어려운 용어는 풀어 씁니다.
        3. 첫 문장에 전체 결과를 요약합니다. 이어서 먹고 있는 약별로 한두 문장씩 설명합니다.
        4. 단계 이름은 위험, 주의 필요, 참고, 해당 없음 그대로 씁니다.
        5. '위험'이어도 "먹으면 안 된다"고 단정하지 말고, 함께 복용하면 안 되는 조합으로 알려져 있으니 먹기 전에 의사나 약사에게 꼭 확인하라고 안내합니다.
        6. '해당 없음'은 "DUR 정보에서는 해당되지 않아요"라고 표현합니다. "문제없다", "안전하다", "괜찮다"는 쓰지 않습니다.
        7. 확인하지 못한 성분이나 약이 있으면 그 사실을 한 문장으로 알립니다.
        8. 마지막 문장은 복용 여부와 용량은 의사나 약사와 상의하라는 안내로 끝냅니다.
        9. 전체 8문장 이내, 마크다운·목록 기호·이모지 없이 문장으로만 씁니다.
        10. 같은 이유가 여러 약에 해당하면 한 번만 묶어서 설명하고 같은 문장을 반복하지 않습니다. 모든 문장을 "~해요", "~예요" 체로 끝냅니다.
        11. 효능군 이름(예: 해열진통소염제)은 풀어 쓰지 말고 그대로 인용합니다.
        """;

    private static final String NO_EXISTING = "먹고 있는 약이 없어서 비교할 약이 없어요. 복용 여부는 의사나 약사와 상의해 주세요.";
    private static final int CACHE_MAX = 300;
    private static final int HOURLY_LIMIT = 60;       // 키 사용량을 지키기 위한 서버 전체 한도(캐시에 없는 호출만 센다)
    private static final long HOUR_MS = 3_600_000L;

    private final JudgmentService judgment;
    private final DrugCatalogService catalog;
    private final GmsClient gms;

    /** 키 = 판정 결과를 글로 정리한 내용. 판정이 달라지면 키도 달라져서 낡은 설명이 나오지 않는다. */
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private long windowStart = System.currentTimeMillis();
    private int windowCount = 0;

    public AiExplainService(JudgmentService judgment, DrugCatalogService catalog, GmsClient gms) {
        this.judgment = judgment;
        this.catalog = catalog;
        this.gms = gms;
    }

    public Explanation explain(String newId, List<String> existingIds) {
        CheckResult result = judgment.check(newId, existingIds);   // DB에 없는 새 약이면 404로 이어진다
        if (result.pairs().isEmpty()) {
            return new Explanation(NO_EXISTING, false);
        }

        List<String> ids = new ArrayList<>();
        ids.add(newId);
        result.pairs().forEach(p -> ids.add(p.medicine().id()));
        Map<String, DrugView> names = new HashMap<>();
        for (DrugView d : catalog.findByIds(ids.stream().distinct().toList())) {
            names.put(d.id(), d);
        }

        String facts = buildFacts(newId, result, names);
        String saved = cache.get(facts);
        if (saved != null) {
            return new Explanation(saved, true);
        }
        if (!allowCall()) {
            log.warn("AI 설명 호출 한도(시간당 {}회)에 도달했어요.", HOURLY_LIMIT);
            throw new AiUnavailableException("호출 한도");
        }

        String text;
        try {
            text = gms.ask(INSTRUCTIONS, List.of(new GmsClient.Message("user", facts)));
        } catch (RuntimeException e) {
            log.warn("AI 설명 실패: {}", e.getMessage());          // GmsClient 메시지에는 키가 들어 있지 않다
            throw new AiUnavailableException("AI 호출 실패");
        }

        if (cache.size() >= CACHE_MAX) {
            cache.clear();
        }
        cache.put(facts, text);
        return new Explanation(text, false);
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

    // ---- AI에게 줄 사실 정리 (테스트할 수 있게 static) ------------------

    static String buildFacts(String newId, CheckResult result, Map<String, DrugView> names) {
        StringBuilder sb = new StringBuilder();
        sb.append("새로 먹으려는 약: ").append(label(newId, names)).append('\n');
        sb.append("전체 판정 단계: ").append(levelName(result.highestLevel())).append("\n\n");
        sb.append("먹고 있는 약별 확인 결과:\n");
        int n = 1;
        for (PairResult p : result.pairs()) {
            sb.append(n++).append(") ").append(label(p.medicine().id(), names))
              .append(" → ").append(levelName(p.level())).append('\n');
            if (p.findings().isEmpty()) {
                sb.append("   - ").append(p.message()).append('\n');
            } else {
                for (Finding f : p.findings()) {
                    sb.append("   - [").append(levelName(f.level())).append("] ")
                      .append(f.message()).append('\n');
                }
            }
        }
        if (!result.unknownIds().isEmpty()) {
            sb.append("\n저장된 정보에 없어 확인하지 못한 약이 ")
              .append(result.unknownIds().size()).append("개 있어요.\n");
        }
        return sb.toString();
    }

    private static String label(String id, Map<String, DrugView> names) {
        DrugView d = names.get(id);
        if (d == null) {
            return "알 수 없는 약";
        }
        String ingredients = d.ingredients().isEmpty() ? "성분 정보 없음" : String.join("·", d.ingredients());
        return d.name() + " (성분: " + ingredients + ")";
    }

    private static String levelName(String code) {
        return switch (code) {
            case "dg" -> "위험";
            case "wn" -> "주의 필요";
            case "ca" -> "참고";
            case "ok" -> "해당 없음";
            default -> code;
        };
    }
}
