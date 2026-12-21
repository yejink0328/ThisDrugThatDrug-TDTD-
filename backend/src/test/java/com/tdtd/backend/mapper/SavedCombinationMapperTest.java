package com.tdtd.backend.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import com.tdtd.backend.domain.SavedCombination;
import com.tdtd.backend.domain.SavedMedicine;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

// 각자 dur_service_test와 필요한 테이블을 준비하고,
// application-local.properties의 DB 계정에 접근 권한을 설정합니다.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/dur_service_test"
})
@Transactional
class SavedCombinationMapperTest {

    @Autowired
    SavedCombinationMapper combinations;

    @Autowired
    MemberMapper members;

    @Autowired
    SavedCombinationTestMapper testMapper;

    private Long owner;
    private Long other;

    @BeforeEach
    void prepareMembers() {
        owner = createMember();
        other = createMember();
    }

    private Long createMember() {
        long kakaoId = ThreadLocalRandom.current()
                .nextLong(1_000_000_000L, Long.MAX_VALUE);

        members.upsertKakaoMember(kakaoId);
        return members.findByKakaoId(kakaoId).id();
    }

    private SavedCombination createCombination(
            Long memberId,
            String name
    ) {
        SavedCombination combination = new SavedCombination();
        combination.setMemberId(memberId);
        combination.setName(name);

        assertThat(combinations.insert(combination)).isEqualTo(1);
        assertThat(combination.getId()).isNotNull();

        return combination;
    }

    private void addMedicine(
            Long combinationId,
            String drugId,
            int order
    ) {
        SavedMedicine medicine = new SavedMedicine(
                drugId,
                "가상약 " + drugId,
                "가상성분 " + drugId,
                order
        );

        assertThat(combinations.insertMedicine(
                combinationId, medicine
        )).isEqualTo(1);
    }

    @Test
    void 조합을_저장하고_조회한다() {
        SavedCombination created =
                createCombination(owner, "아침약");

        SavedCombination found =
                combinations.findById(owner, created.getId());

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(created.getId());
        assertThat(found.getMemberId()).isEqualTo(owner);
        assertThat(found.getName()).isEqualTo("아침약");
        assertThat(found.getSavedAt()).isNotNull();

        assertThat(combinations.findAllByMemberId(owner))
                .extracting(SavedCombination::getId)
                .containsExactly(created.getId());

        assertThat(combinations.findAllByMemberId(other))
                .isEmpty();

        assertThat(combinations.countByName(owner, "아침약"))
                .isEqualTo(1);

        assertThat(combinations.countByName(owner, "없는 이름"))
                .isZero();

        assertThat(combinations.countByName(other, "아침약"))
                .isZero();
    }

    @Test
    void 구성약품은_입력시점이_아닌_표시순서대로_조회한다() {
        Long id = createCombination(owner, "아침약").getId();

        // 표시 순서와 반대로 INSERT
        addMedicine(id, "TEST-B", 1);
        addMedicine(id, "TEST-A", 0);

        assertThat(combinations.findMedicines(owner, id))
                .containsExactly(
                        new SavedMedicine(
                                "TEST-A",
                                "가상약 TEST-A",
                                "가상성분 TEST-A",
                                0
                        ),
                        new SavedMedicine(
                                "TEST-B",
                                "가상약 TEST-B",
                                "가상성분 TEST-B",
                                1
                        )
                );
    }

    @Test
    void 이름과_순서에_관계없이_같은_구성을_찾는다() {
        Long id = createCombination(owner, "아침약").getId();

        addMedicine(id, "TEST-A", 0);
        addMedicine(id, "TEST-B", 1);

        // 순서가 달라도 같은 구성
        SavedCombination same =
                combinations.findSameComposition(
                        owner,
                        List.of("TEST-B", "TEST-A"),
                        2
                );

        assertThat(same).isNotNull();
        assertThat(same.getId()).isEqualTo(id);

        // 이름을 받지 않는 조회이므로 조합명과 무관하게 검색
        assertThat(same.getName()).isEqualTo("아침약");

        // 일부 약만 일치하면 다른 구성
        assertThat(combinations.findSameComposition(
                owner,
                List.of("TEST-A"),
                1
        )).isNull();

        // 약 개수가 같아도 구성 약이 다르면 불일치
        assertThat(combinations.findSameComposition(
                owner,
                List.of("TEST-A", "TEST-C"),
                2
        )).isNull();

        // 기존 구성에 약이 추가된 요청도 불일치
        assertThat(combinations.findSameComposition(
                owner,
                List.of("TEST-A", "TEST-B", "TEST-C"),
                3
        )).isNull();

        // 다른 회원에게는 같은 구성도 조회되지 않음
        assertThat(combinations.findSameComposition(
                other,
                List.of("TEST-A", "TEST-B"),
                2
        )).isNull();
    }

    @Test
    void 다른회원은_조합을_조회하거나_삭제할수없다() {
        Long id = createCombination(owner, "아침약").getId();

        addMedicine(id, "TEST-A", 0);

        assertThat(combinations.findById(other, id)).isNull();
        assertThat(combinations.findMedicines(other, id))
                .isEmpty();

        assertThat(combinations.deleteById(other, id))
                .isZero();

        // 접근 거절 후에도 소유자의 데이터는 그대로 유지
        assertThat(combinations.findById(owner, id))
                .isNotNull();

        assertThat(testMapper.countMedicines(id))
                .isEqualTo(1);
    }

    @Test
    void 조합을_삭제하면_그조합의_구성기록만_함께삭제된다() {
        Long deleteId =
                createCombination(owner, "삭제할 조합").getId();

        Long keepId =
                createCombination(owner, "유지할 조합").getId();

        addMedicine(deleteId, "TEST-A", 0);
        addMedicine(deleteId, "TEST-B", 1);

        // 같은 약이 다른 조합에도 포함된 상황
        addMedicine(keepId, "TEST-A", 0);

        assertThat(testMapper.countMedicines(deleteId))
                .isEqualTo(2);

        assertThat(combinations.deleteById(owner, deleteId))
                .isEqualTo(1);

        assertThat(combinations.findById(owner, deleteId))
                .isNull();

        // JOIN 없이 구성 테이블을 직접 확인
        assertThat(testMapper.countMedicines(deleteId))
                .isZero();

        // 다른 조합과 그 구성 기록은 유지
        assertThat(combinations.findById(owner, keepId))
                .isNotNull();

        assertThat(testMapper.countMedicines(keepId))
                .isEqualTo(1);

        assertThat(combinations.findAllByMemberId(owner))
                .extracting(SavedCombination::getId)
                .containsExactly(keepId);

        // 이미 삭제된 조합은 삭제 건수 0
        assertThat(combinations.deleteById(owner, deleteId))
                .isZero();
    }
    // 테스트 전용 MyBatis Mapper: 이 파일 안에서 함께 관리
@Mapper
interface SavedCombinationTestMapper {

    @Select("""
            SELECT COUNT(*)
            FROM saved_combination_medicine
            WHERE combination_id = #{combinationId}
            """)
    int countMedicines(
            @Param("combinationId") Long combinationId
    );
}
}