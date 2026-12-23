package com.tdtd.backend.ai;

import com.tdtd.backend.client.EasyDrugClient;
import com.tdtd.backend.client.EasyDrugClient.Leaflet;
import com.tdtd.backend.drug.DrugCatalogService.DrugView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * AI 설명·질문에 함께 줄 약 설명서(e약은요)를 가져오고, 설명서의 주의 문구와 지금 먹는 약의 성분이 겹치는지,
 * 이용자가 적은 증상이 지금 먹는 약 설명서의 부작용 문구에 있는지 대조한다.
 * 설명서는 추가하려는 약과 지금 먹는 약(최대 3개)을 동시에 가져오고, 합쳐서 5초가 넘으면 받은 것만 쓴다.
 * 한 번 받은 결과(없음 포함)는 서버 메모리에 저장하고, 실패한 호출은 저장하지 않는다.
 */
@Service
public class LeafletService {

    private static final Logger log = LoggerFactory.getLogger(LeafletService.class);

    private static final long TIMEOUT_MS = 5000;   // AI 응답이 Netlify 제한(26초)에 걸리지 않게 짧게 기다린다
    private static final int MAX_EXISTING = 3;
    private static final int CACHE_MAX = 500;
    private static final int HOURLY_LIMIT = 200;
    private static final long HOUR_MS = 3_600_000L;

    /** 성분 이름 끝의 염·형태 표기. 설명서에는 이걸 뗀 이름으로 적히는 경우가 많다. 긴 것부터 뗀다. */
    static final List<String> SALT_SUFFIXES = List.of(
        "브롬화수소산염", "타르타르산염", "베실산염", "말레산염", "시트르산염", "푸마르산염", "숙신산염",
        "메실산염", "아세트산염", "염산염", "황산염", "인산염", "질산염", "트로메타민",
        "나트륨", "칼륨", "칼슘", "마그네슘", "수화물", "무수물");

    private final EasyDrugClient client;
    private final boolean enabled;
    private final Map<String, Optional<Leaflet>> cache = new ConcurrentHashMap<>();
    private long windowStart = System.currentTimeMillis();
    private int windowCount = 0;

    public LeafletService(EasyDrugClient client, @Value("${leaflet.enabled:true}") boolean enabled) {
        this.client = client;
        this.enabled = enabled;
    }

    /**
     * 이용자가 적은 증상과 설명서의 부작용·주의 문구를 짝짓는 사전.
     * user: 이용자가 쓰는 말(띄어쓰기 없이), doc: 설명서에 쓰이는 말. 약사 검수 전 목록이다.
     */
    record SymptomWord(String label, List<String> user, List<String> doc) {}

    static final List<SymptomWord> SYMPTOMS = List.of(
        new SymptomWord("두통", List.of("두통", "머리가아프", "머리아프", "머리가지끈", "머리가띵"), List.of("두통")),
        new SymptomWord("어지러움", List.of("어지러", "어지럽", "어지럼", "현기증"), List.of("어지러", "어지럼", "현기증")),
        new SymptomWord("속쓰림·위 불편", List.of("속쓰", "속이쓰", "위가쓰", "속이아프", "위가아프", "위통", "속이더부룩", "소화가안"),
            List.of("속쓰림", "위통", "위장장애", "소화불량", "위부불쾌", "위장관")),
        new SymptomWord("메스꺼움·구토", List.of("메스꺼", "울렁", "구역", "토할것", "토했", "구토"), List.of("구역", "구토", "메스꺼")),
        new SymptomWord("졸음", List.of("졸려", "졸음", "졸리"), List.of("졸음")),
        new SymptomWord("발진·가려움", List.of("발진", "두드러기", "가려", "가렵", "피부가붉"), List.of("발진", "두드러기", "가려움", "소양")),
        new SymptomWord("붓기", List.of("붓", "부었", "부종"), List.of("부종", "부기")),
        new SymptomWord("변비", List.of("변비"), List.of("변비")),
        new SymptomWord("설사", List.of("설사"), List.of("설사")),
        new SymptomWord("복통", List.of("배가아프", "복통", "배아프"), List.of("복통")),
        new SymptomWord("기침", List.of("기침"), List.of("기침")),
        new SymptomWord("입마름", List.of("입이마르", "입마름", "입이건조", "목이마르"), List.of("입마름", "구갈", "구강건조")),
        new SymptomWord("두근거림", List.of("두근", "심장이빨리", "가슴이뛰"), List.of("두근", "심계항진")),
        new SymptomWord("잠이 안 옴", List.of("잠이안", "불면", "잠을못"), List.of("불면")));

    /**
     * AI에게 줄 설명서 칸들. 넣을 내용이 없으면 빈 글.
     * @param names   추가하려는 약과 지금 먹는 약 (id → 이름·성분)
     * @param symptom 이용자가 적은 증상(정리된 글, 없으면 빈 글)
     */
    public String block(String newId, Map<String, DrugView> names, String symptom) {
        List<String> existingIds = names.keySet().stream().filter(id -> !id.equals(newId)).sorted().toList();
        List<String> ids = new ArrayList<>();
        ids.add(newId);
        ids.addAll(existingIds.stream().limit(MAX_EXISTING).toList());
        Map<String, Optional<Leaflet>> found = findAll(ids);
        StringBuilder sb = new StringBuilder();

        Optional<Leaflet> main = found.getOrDefault(newId, Optional.empty());
        if (main.isPresent()) {
            Leaflet l = main.get();
            DrugView newDrug = names.get(newId);
            sb.append("[약 설명서] (식약처 e약은요, 추가하려는 약 ")
                .append(newDrug == null ? l.itemName() : newDrug.name()).append(")\n");
            line(sb, "효능", l.efficacy());
            line(sb, "사용법", l.usage());
            line(sb, "경고", l.warning());
            line(sb, "주의사항", l.caution());
            line(sb, "상호작용", l.interaction());
            line(sb, "부작용", l.sideEffect());
            sb.append('\n');
        }

        StringBuilder others = new StringBuilder();
        for (String id : existingIds) {
            Optional<Leaflet> o = found.getOrDefault(id, Optional.empty());
            if (o.isPresent() && !o.get().efficacy().isBlank()) {
                others.append("- ").append(nameOf(names, id)).append(": ").append(o.get().efficacy()).append('\n');
            }
        }
        if (others.length() > 0) {
            sb.append("[지금 먹는 약의 설명서 효능]\n").append(others).append('\n');
        }

        if (main.isPresent()) {
            List<String> overlaps = overlaps(main.get(), newId, names);
            sb.append("[설명서 대조] (추가하려는 약 설명서의 경고·주의사항·상호작용 문구와 지금 먹는 약의 성분을 비교한 결과)\n");
            if (overlaps.isEmpty()) {
                sb.append("- 설명서 문구에 지금 먹는 약의 성분 이름이 나오지 않아요.\n");
            } else {
                overlaps.forEach(o -> sb.append("- ").append(o).append('\n'));
            }
            sb.append('\n');
        }

        List<String> sideEffects = sideEffectMatches(symptom, existingIds, found, names);
        if (!sideEffects.isEmpty()) {
            sb.append("[부작용 대조] (이용자가 적은 증상과 지금 먹는 약 설명서의 부작용·주의 문구를 비교한 결과)\n");
            sideEffects.forEach(o -> sb.append("- ").append(o).append('\n'));
            sb.append('\n');
        }
        return sb.toString();
    }

    /** 이용자가 적은 증상이 지금 먹는 약 설명서의 부작용·주의 문구에도 나오는지 찾는다. */
    static List<String> sideEffectMatches(String symptom, List<String> existingIds,
                                          Map<String, Optional<Leaflet>> found, Map<String, DrugView> names) {
        List<String> lines = new ArrayList<>();
        String said = symptom == null ? "" : symptom.replaceAll("\\s+", "");
        if (said.isEmpty()) {
            return lines;
        }
        for (String id : existingIds) {
            Optional<Leaflet> o = found.getOrDefault(id, Optional.empty());
            if (o.isEmpty()) {
                continue;
            }
            Leaflet l = o.get();
            String doc = String.join(" ", l.sideEffect(), l.caution(), l.warning()).replaceAll("\\s+", "");
            for (SymptomWord w : SYMPTOMS) {
                boolean userSaid = w.user().stream().anyMatch(said::contains);
                String docWord = w.doc().stream().filter(doc::contains).findFirst().orElse(null);
                if (userSaid && docWord != null) {
                    lines.add("지금 먹는 " + nameOf(names, id) + "의 설명서 부작용·주의 문구에 '" + docWord
                        + "'이(가) 적혀 있어요. 이용자가 적은 증상(" + w.label() + ")과 관련 있을 수 있어요.");
                }
            }
        }
        return lines;
    }

    /** 설명서의 주의 문구에 지금 먹는 약의 성분 이름(염 표기를 뗀 이름 포함)이 나오는지 찾는다. */
    static List<String> overlaps(Leaflet l, String newId, Map<String, DrugView> names) {
        String text = String.join(" ", l.warning(), l.caution(), l.interaction());
        Set<String> lines = new LinkedHashSet<>();
        names.forEach((id, d) -> {
            if (id.equals(newId) || d.ingredients() == null) {
                return;
            }
            for (String ing : d.ingredients()) {
                for (String form : forms(ing)) {
                    if (text.contains(form)) {
                        lines.add("설명서에 '" + form + "'이(가) 적혀 있는데, 지금 먹는 " + d.name()
                            + "에도 이 성분(" + ing + ")이 들어 있어요.");
                        break;
                    }
                }
            }
        });
        return new ArrayList<>(lines);
    }

    /** 성분 이름과, 끝의 염·형태 표기를 뗀 이름(두 글자 이상일 때). */
    static List<String> forms(String ingredient) {
        List<String> forms = new ArrayList<>();
        String name = ingredient == null ? "" : ingredient.trim();
        if (name.length() < 2) {
            return forms;
        }
        forms.add(name);
        String base = name;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (String suffix : SALT_SUFFIXES) {
                if (base.endsWith(suffix) && base.length() - suffix.length() >= 2) {
                    base = base.substring(0, base.length() - suffix.length());
                    changed = true;
                    break;
                }
            }
        }
        if (!base.equals(name)) {
            forms.add(base);
        }
        return forms;
    }

    /** 여러 약의 설명서를 동시에 가져온다. 합쳐서 TIMEOUT_MS 가 지나면 그때까지 받은 것만 돌려준다. */
    Map<String, Optional<Leaflet>> findAll(List<String> ids) {
        Map<String, Optional<Leaflet>> out = new LinkedHashMap<>();
        if (!enabled || !client.hasKey()) {
            return out;
        }
        Map<String, CompletableFuture<Optional<Leaflet>>> calls = new LinkedHashMap<>();
        for (String id : ids) {
            if (id == null || !id.matches("\\d{1,20}")) {
                continue;
            }
            Optional<Leaflet> saved = cache.get(id);
            if (saved != null) {
                out.put(id, saved);
            } else if (allowCall()) {
                calls.put(id, CompletableFuture.supplyAsync(() -> client.findByItemSeq(id)));
            }
        }
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        boolean late = false;
        for (var e : calls.entrySet()) {
            try {
                long left = Math.max(1, deadline - System.currentTimeMillis());
                Optional<Leaflet> result = e.getValue().get(left, TimeUnit.MILLISECONDS);
                if (cache.size() >= CACHE_MAX) {
                    cache.clear();
                }
                cache.put(e.getKey(), result);
                out.put(e.getKey(), result);
            } catch (TimeoutException ex) {
                e.getValue().cancel(true);
                late = true;
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ex) {
                Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                log.warn("약 설명서를 가져오지 못했어요: {}", cause.getClass().getSimpleName());   // 키가 섞이지 않게 종류만
            }
        }
        if (late) {
            log.warn("약 설명서 응답이 늦어 일부를 건너뛰었어요.");
        }
        return out;
    }

    private static String nameOf(Map<String, DrugView> names, String id) {
        DrugView d = names.get(id);
        return d == null ? id : d.name();
    }

    private static void line(StringBuilder sb, String label, String value) {
        if (value != null && !value.isBlank()) {
            sb.append(label).append(": ").append(value).append('\n');
        }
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
