package com.tdtd.backend.service;

import com.tdtd.backend.domain.SavedCombination;
import com.tdtd.backend.domain.SavedMedicine;
import com.tdtd.backend.mapper.DrugIngredientMapper;
import com.tdtd.backend.mapper.DrugMapper;
import com.tdtd.backend.mapper.MemberMapper;
import com.tdtd.backend.mapper.SavedCombinationMapper;
import java.util.HashSet;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

//최종 조합명을 전달받는 공통 저장 서비스

@Service
public class SavedCombinationService {

    private final SavedCombinationMapper combinations;
    private final MemberMapper members;
    private final DrugMapper drugs;
    private final DrugIngredientMapper ingredients;

    public SavedCombinationService(
            SavedCombinationMapper combinations,
            MemberMapper members,
            DrugMapper drugs,
            DrugIngredientMapper ingredients
    ) {
        this.combinations = combinations;
        this.members = members;
        this.drugs = drugs;
        this.ingredients = ingredients;
    }

    public record SaveResult(
            SavedCombination combination,
            boolean alreadySaved
    ) {}

    public enum DuplicateKind {
        NAME, COMPOSITION
    }

    public record CombinationResponse(Long id, String name, LocalDateTime savedAt,
            List<SavedMedicine> medicines) {}

    @Transactional(readOnly = true)
    public List<CombinationResponse> list(Long memberId) {
        return combinations.findAllByMemberId(memberId).stream()
                .map(c -> new CombinationResponse(c.getId(), c.getName(), c.getSavedAt(),
                        combinations.findMedicines(memberId, c.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public CombinationResponse get(Long memberId, Long id) {
        var c = combinations.findById(memberId, id);
        if (c == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return new CombinationResponse(c.getId(), c.getName(), c.getSavedAt(),
                combinations.findMedicines(memberId, id));
    }

    public static class DuplicateCombinationException
            extends RuntimeException {

        private final DuplicateKind kind;

        public DuplicateCombinationException(DuplicateKind kind) {
            super(kind.name());
            this.kind = kind;
        }

        public DuplicateKind getKind() {
            return kind;
        }
    }

    //일부만 저장되는 문제 방지
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SaveResult save(
            Long memberId,
            String rawName,
            List<String> drugIds
    ) {
        String name = rawName == null ? "" : rawName.strip();
        boolean automaticName = name.isBlank();

        // 이름 미입력은 허용하고, 나머지 입력값은 검사
        if (memberId == null
                || name.length() > 100
                || drugIds == null
                || drugIds.isEmpty()) {
            throw new IllegalArgumentException("저장 정보가 올바르지 않습니다.");
        }

        if (drugIds.stream().anyMatch(
                id -> id == null || id.isBlank())
                || new HashSet<>(drugIds).size() != drugIds.size()) {
            throw new IllegalArgumentException("약 ID가 없거나 중복되었습니다.");
        }

        // 같은 회원의 저장 요청을 한 번에 하나씩 처리
        // members == MemberMapper.xml의 sql
        if (members.findByIdForUpdate(memberId) == null) {
            throw new IllegalArgumentException("존재하지 않는 회원입니다.");
        }

         // 기본 이름을 만들기 전에 동일 구성부터 확인
        var existing = combinations.findSameComposition(
                memberId, drugIds, drugIds.size());

        if (existing != null) {
             // 이름 미입력 재요청 또는 같은 이름·구성 재요청
            // 같은 이름과 구성으로 다시 온 요청은 기존 결과 반환
            if (automaticName || existing.getName().equals(name)) {
                return new SaveResult(existing, true);
            }

            throw new DuplicateCombinationException(
                    DuplicateKind.COMPOSITION);
        }

        if (automaticName) {
        // 사용하지 않는 가장 작은 번호 선택
        int number = 1;

        do {
            name = "복용약 " + number;
            number++;
        } while (combinations.countByName(memberId, name) > 0);

    }  else if (combinations.countByName(memberId, name) > 0) {
        // 사용자가 직접 입력한 이름은 중복이면 거절
            throw new DuplicateCombinationException(DuplicateKind.NAME);
        }

        SavedCombination combination = new SavedCombination();
        combination.setMemberId(memberId);
        combination.setName(name);

        if (combinations.insert(combination) != 1) {
            throw new IllegalStateException("조합 저장에 실패했습니다.");
        }

        for (int i = 0; i < drugIds.size(); i++) {
            String drugId = drugIds.get(i);
            var drug = drugs.findByItemSeq(drugId);

            if (drug == null) {
                throw new IllegalArgumentException(
                        "존재하지 않는 약입니다: " + drugId);
            }

            String ingredient = ingredients.findByItemSeq(drugId)
                    .stream()
                    .map(value -> value.ingredientName())
                    .distinct()
                    .collect(Collectors.joining(", "));

            SavedMedicine medicine = new SavedMedicine(
                    drug.itemSeq(),
                    drug.itemName(),
                    ingredient,
                    i
            );

            if (combinations.insertMedicine(
                    combination.getId(), medicine) != 1) {
                throw new IllegalStateException("구성 약품 저장에 실패했습니다.");
            }
        }

        return new SaveResult(
                combinations.findById(memberId, combination.getId()),
                false
        );
    }

    //삭제
    @Transactional
    public boolean delete(Long memberId, Long combinationId) {
        if (memberId == null || combinationId == null) {
            throw new IllegalArgumentException("식별 정보가 없습니다.");
        }

        if (members.findByIdForUpdate(memberId) == null) {
            throw new IllegalArgumentException("존재하지 않는 회원입니다.");
        }

        return combinations.deleteById(memberId, combinationId) == 1;
    }
}
