package com.tdtd.backend.judgment;

import com.tdtd.backend.domain.ContraHit;
import com.tdtd.backend.domain.EfficacyHit;
import com.tdtd.backend.domain.IngredientDupHit;
import com.tdtd.backend.domain.UnmappedIngredient;
import com.tdtd.backend.judgment.CheckResult.Finding;
import com.tdtd.backend.judgment.CheckResult.Medicine;
import com.tdtd.backend.judgment.CheckResult.PairResult;
import com.tdtd.backend.mapper.JudgmentMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** DB에 저장된 DUR 정보만으로 새 약과 먹는 약들의 조합을 판정한다. 외부 API는 부르지 않는다. */
@Service
public class JudgmentService {

    private static final String NONE_MESSAGE = "DUR 정보에서는 해당되지 않아요.";

    private final JudgmentMapper mapper;

    public JudgmentService(JudgmentMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public CheckResult check(String newId, List<String> existingIdsIn) {
        List<String> existing = existingIdsIn == null ? List.of()
            : existingIdsIn.stream().distinct().filter(id -> !id.equals(newId)).toList();

        List<String> all = new ArrayList<>();
        all.add(newId);
        all.addAll(existing);
        Set<String> known = new HashSet<>(mapper.findKnownIds(all));
        if (!known.contains(newId)) {
            throw new UnknownDrugException(newId);
        }
        List<String> knownExisting = existing.stream().filter(known::contains).toList();
        List<String> unknown = existing.stream().filter(id -> !known.contains(id)).toList();

        Map<String, List<Finding>> found = new HashMap<>();
        Map<String, List<String>> unmapped = new HashMap<>();
        Set<String> noIngredients = new HashSet<>();          // 성분 정보가 없는 약 (예: 일부 마약류는 API가 성분을 주지 않음)
        if (!knownExisting.isEmpty()) {                       // 빈 목록으로 IN () 을 만들지 않는다
            for (ContraHit h : mapper.findContraindications(newId, knownExisting)) {
                found.computeIfAbsent(h.existingItemSeq(), k -> new ArrayList<>()).add(contra(h));
            }
            for (IngredientDupHit h : mapper.findIngredientDuplicates(newId, knownExisting)) {
                found.computeIfAbsent(h.existingItemSeq(), k -> new ArrayList<>()).add(ingredientDup(h));
            }
            for (EfficacyHit h : mapper.findEfficacyDuplicates(newId, knownExisting)) {
                found.computeIfAbsent(h.existingItemSeq(), k -> new ArrayList<>()).add(efficacyDup(h));
            }
            List<String> ids = new ArrayList<>();
            ids.add(newId);
            ids.addAll(knownExisting);
            for (UnmappedIngredient u : mapper.findUnmapped(ids)) {
                unmapped.computeIfAbsent(u.itemSeq(), k -> new ArrayList<>()).add(u.ingredientName());
            }
            noIngredients.addAll(mapper.findWithoutIngredients(ids));
        }
        List<String> newUnmapped = unmapped.getOrDefault(newId, List.of());

        List<PairResult> pairs = new ArrayList<>();
        for (String id : existing) {
            if (!known.contains(id)) {
                pairs.add(unknownPair(id));
                continue;
            }
            List<Finding> findings = new ArrayList<>(found.getOrDefault(id, List.of()));
            Set<String> names = new LinkedHashSet<>(newUnmapped);
            names.addAll(unmapped.getOrDefault(id, List.of()));
            if (!names.isEmpty()) {
                findings.add(outOfScope(new ArrayList<>(names), !findings.isEmpty()));
            }
            // 성분을 모르면 '해당 없음'으로 보이면 안 된다: 확인하지 못했다고 알린다
            if (noIngredients.contains(newId) || noIngredients.contains(id)) {
                findings.add(noIngredientInfo());
            }
            pairs.add(toPair(id, findings));
        }
        // 높은 단계가 먼저. 같은 단계는 요청한 순서를 지킨다(정렬이 안정적이다).
        pairs.sort(Comparator.comparingInt((PairResult p) -> -Level.ofCode(p.level()).rank()));

        String highest = pairs.isEmpty() ? Level.NONE.code() : pairs.get(0).level();
        return new CheckResult(highest, pairs, unknown);
    }

    // ---- 근거 만들기 ------------------------------------------------

    private static Finding contra(ContraHit h) {
        String msg = "병용금기예요 (" + h.newIngredient() + " + " + h.existingIngredient() + ")."
            + (h.reason() == null || h.reason().isBlank() ? "" : " 사유: " + endSentence(h.reason()));
        return new Finding("CONTRAINDICATION", Level.DANGER.code(), msg,
            h.newIngredient(), h.existingIngredient(), h.reason(), null, null, null);
    }

    /** 문장이 마침표 등으로 끝나지 않으면 마침표를 붙인다. (다음 문장과 이어 읽히지 않게) */
    private static String endSentence(String s) {
        String t = s.trim();
        return t.endsWith(".") || t.endsWith("!") || t.endsWith("?") ? t : t + ".";
    }

    private static Finding ingredientDup(IngredientDupHit h) {
        boolean sameCode = "CODE".equals(h.matchBy());
        String msg = sameCode
            ? "같은 성분(" + h.ingredientName() + ")이 들어 있어요. 겹쳐 먹으면 과다 복용이 될 수 있어요."
            : "이름이 같은 성분(" + h.ingredientName() + ")이 들어 있어요. 같은 성분일 수 있으니 확인해 주세요.";
        return new Finding("INGREDIENT_DUPLICATE", (sameCode ? Level.CAUTION : Level.INFO).code(), msg,
            h.ingredientName(), h.ingredientName(), null, h.matchBy(), null, null);
    }

    private static Finding efficacyDup(EfficacyHit h) {
        String msg = "같은 효능군(" + h.groupName() + ")의 약이에요. 비슷한 작용의 약을 함께 먹는 것일 수 있어요.";
        return new Finding("EFFICACY_DUPLICATE", Level.CAUTION.code(), msg,
            null, null, null, null, h.groupName(), null);
    }

    private static Finding outOfScope(List<String> names, boolean hasOtherFindings) {
        String joined = String.join(", ", names);
        String msg = hasOtherFindings
            ? "일부 성분(" + joined + ")은 DUR 정보에서 찾지 못해 확인하지 못했어요."
            : "확인한 성분에서는 DUR 정보에 해당되는 내용이 없었어요. 다만 일부 성분(" + joined
              + ")은 DUR 정보에서 찾지 못해 확인하지 못했어요.";
        return new Finding("OUT_OF_SCOPE", Level.INFO.code(), msg, null, null, null, null, null, names);
    }

    private static Finding noIngredientInfo() {
        String msg = "성분 정보가 제공되지 않는 약이 있어 함께 먹을 때 주의사항을 확인하지 못했어요. "
            + "주의사항이 없다는 뜻이 아니니 의사·약사와 상담해 주세요.";
        return new Finding("OUT_OF_SCOPE", Level.INFO.code(), msg, null, null, null, null, null, null);
    }

    private static PairResult unknownPair(String id) {
        String msg = "저장된 정보에 없는 약이라 병용 여부를 확인하지 못했어요. 의사·약사와 상담해 주세요.";
        var f = new Finding("UNKNOWN_DRUG", Level.INFO.code(), msg, null, null, null, null, null, null);
        return new PairResult(new Medicine(id), Level.INFO.code(), msg, List.of(f));
    }

    private static PairResult toPair(String id, List<Finding> findings) {
        if (findings.isEmpty()) {
            return new PairResult(new Medicine(id), Level.NONE.code(), NONE_MESSAGE, List.of());
        }
        List<Finding> sorted = findings.stream()
            .sorted(Comparator.comparingInt((Finding f) -> -Level.ofCode(f.level()).rank()))
            .toList();
        String message = sorted.stream().map(Finding::message).collect(Collectors.joining(" "));
        return new PairResult(new Medicine(id), sorted.get(0).level(), message, sorted);
    }
}