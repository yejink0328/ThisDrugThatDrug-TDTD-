package com.tdtd.backend.service;

import com.tdtd.backend.domain.SavedMedicine;
import com.tdtd.backend.mapper.DrugMapper;
import com.tdtd.backend.mapper.MemberMapper;
import com.tdtd.backend.mapper.SavedCombinationMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 각자 dur_service_test와 필요한 테이블을 준비하고,
// application-local.properties의 DB 계정에 접근 권한을 설정합니다.
@SpringBootTest(properties = {
        "spring.sql.init.mode=always",
        "spring.sql.init.schema-locations=file:sql/member_withdrawal.sql",
        "spring.datasource.url=jdbc:mysql://localhost:3306/dur_service_test"
})
class SavedCombinationServiceTest {

    @Autowired
    SavedCombinationService service;

    @Autowired
    SavedCombinationMapper combinations;

    @Autowired
    MemberMapper members;

    @Autowired
    DrugMapper drugs;

    @Autowired
    ServiceTestMapper testMapper;

    private Long memberId;
    private String drugA;
    private String drugB;
    private String missingDrug;

    @BeforeEach
    void prepare() {
        // 테스트마다 다른 ID를 사용해서 서로 영향을 주지 않도록 준비
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        drugA = "TA-" + suffix;
        drugB = "TB-" + suffix;
        missingDrug = "TM-" + suffix;

        long kakaoId = ThreadLocalRandom.current()
                .nextLong(1_000_000_000L, Long.MAX_VALUE);

        members.upsertKakaoMember(kakaoId);
        memberId = members.findByKakaoId(kakaoId).id();

        // 실제 약 대신 테스트용 가상 약 생성
        drugs.upsert(drugA, "가상약 A");
        drugs.upsert(drugB, "가상약 B");

        // missingDrug는 일부러 DB에 저장하지 않음
    }

    @Test
    void pendingWithdrawalBlocksAccess() {
        members.enqueueWithdrawal(memberId);
        assertThat(members.findById(memberId)).isNull();
        assertThat(members.findByIdForUpdate(memberId)).isNull();
        assertThat(members.lockForWithdrawal(memberId)).isNotNull();
        assertThat(members.withdrawalState(memberId)).isFalse();
        members.markUnlinked(memberId);
        assertThat(members.withdrawalState(memberId)).isTrue();
    }

    @AfterEach
    void cleanup() {
        // 회원을 삭제하면 해당 회원의 조합·구성 기록도 CASCADE 삭제
        if (memberId != null) {
            members.deleteById(memberId);
        }

        // 이 테스트가 만든 가상 약만 삭제
        if (drugA != null) {
            testMapper.deleteDrug(drugA);
        }
        if (drugB != null) {
            testMapper.deleteDrug(drugB);
        }
    }

    @Test
    void 조합과_구성약품을_함께_저장한다() {
        var result = service.save(
                memberId,
                "아침약",
                List.of(drugA, drugB)
        );

        assertThat(result.alreadySaved()).isFalse();
        assertThat(result.combination().getId()).isNotNull();
        assertThat(result.combination().getName()).isEqualTo("아침약");
        assertThat(result.combination().getSavedAt()).isNotNull();

        assertThat(combinations.findAllByMemberId(memberId))
                .hasSize(1);

        assertThat(combinations.findMedicines(
                memberId,
                result.combination().getId()
        ))
                .extracting(SavedMedicine::drugId)
                .containsExactly(drugA, drugB);
    }

    @Test
    void 같은이름으로_다른구성을_저장하면_이름중복으로_거절한다() {
        service.save(memberId, "아침약", List.of(drugA));

        var error = assertThrows(
                SavedCombinationService.DuplicateCombinationException.class,
                () -> service.save(
                        memberId,
                        "아침약",
                        List.of(drugB)
                )
        );

        assertThat(error.getKind())
                .isEqualTo(SavedCombinationService.DuplicateKind.NAME);

        // 실패한 두 번째 요청이 추가 저장되지 않았는지 확인
        assertThat(combinations.findAllByMemberId(memberId))
                .hasSize(1);

        assertThat(combinations.countByName(memberId, "아침약"))
                .isEqualTo(1);

        assertThat(testMapper.countMedicinesByDrugId(drugB))
                .isZero();
    }

    @Test
    void 이름과_순서를_바꿔도_같은구성이면_구성중복으로_거절한다() {
        service.save(
                memberId,
                "아침약",
                List.of(drugA, drugB)
        );

        var error = assertThrows(
                SavedCombinationService.DuplicateCombinationException.class,
                () -> service.save(
                        memberId,
                        "저녁약",
                        List.of(drugB, drugA)
                )
        );

        assertThat(error.getKind())
                .isEqualTo(
                        SavedCombinationService.DuplicateKind.COMPOSITION
                );

        assertThat(combinations.findAllByMemberId(memberId))
                .hasSize(1);

        assertThat(combinations.countByName(memberId, "저녁약"))
                .isZero();
    }

    @Test
    void 같은이름과_구성의_재요청은_기존결과를_반환한다() {
        var first = service.save(
                memberId,
                "아침약",
                List.of(drugA, drugB)
        );

        var second = service.save(
                memberId,
                "아침약",
                List.of(drugB, drugA)
        );

        assertThat(first.alreadySaved()).isFalse();
        assertThat(second.alreadySaved()).isTrue();

        assertThat(second.combination().getId())
                .isEqualTo(first.combination().getId());

        assertThat(combinations.findAllByMemberId(memberId))
                .hasSize(1);
    }

    @Test
    void 빈목록과_중복약ID는_저장하지_않는다() {
        assertThatThrownBy(() -> service.save(
                memberId,
                "빈 조합",
                List.of()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.save(
                memberId,
                "중복 선택",
                List.of(drugA, drugA)
        )).isInstanceOf(IllegalArgumentException.class);

        assertThat(combinations.findAllByMemberId(memberId))
                .isEmpty();
    }

    @Test
    void 두번째약에서_실패하면_조합과_첫번째약도_롤백한다() {
        var error = assertThrows(
                IllegalArgumentException.class,
                () -> service.save(
                        memberId,
                        "실패할 조합",
                        List.of(drugA, missingDrug)
                )
        );

        // 입력 검사에서 거절된 것이 아니라,
        // 실제로 두 번째 약 조회까지 진행하고 실패했는지 확인
        assertThat(error.getMessage()).contains(missingDrug);

        // 앞서 INSERT한 조합이 남으면 안 됨
        assertThat(combinations.findAllByMemberId(memberId))
                .isEmpty();

        // 첫 번째 약의 구성 기록도 남으면 안 됨
        assertThat(testMapper.countMedicinesByDrugId(drugA))
                .isZero();
    }

    @Test
    void 동일구성을_동시에_저장해도_하나만_저장된다()
            throws Exception {

        var executor = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);

        List<Future<SavedCombinationService.SaveResult>> futures =
                new ArrayList<>();

        try {
            for (String name : List.of("아침약", "저녁약")) {
                futures.add(executor.submit(() -> {
                    ready.countDown();

                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("시작 대기 시간 초과");
                    }

                    return service.save(
                            memberId,
                            name,
                            List.of(drugA, drugB)
                    );
                }));
            }

            assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();

            // 두 작업을 동시에 출발시킴
            start.countDown();

            int successCount = 0;
            int duplicateCount = 0;

            for (var future : futures) {
                try {
                    future.get(20, TimeUnit.SECONDS);
                    successCount++;
                } catch (ExecutionException error) {
                    assertThat(error.getCause()).isInstanceOf(
                            SavedCombinationService
                                    .DuplicateCombinationException.class
                    );

                    var duplicate =
                            (SavedCombinationService
                                    .DuplicateCombinationException)
                                    error.getCause();

                    assertThat(duplicate.getKind())
                            .isEqualTo(
                                    SavedCombinationService
                                            .DuplicateKind.COMPOSITION
                            );

                    duplicateCount++;
                }
            }

            // 어느 이름의 요청이 먼저 성공할지는 정하지 않음
            assertThat(successCount).isEqualTo(1);
            assertThat(duplicateCount).isEqualTo(1);

            assertThat(combinations.findAllByMemberId(memberId))
                    .hasSize(1);

            assertThat(testMapper.countMedicinesByDrugId(drugA))
                    .isEqualTo(1);

            assertThat(testMapper.countMedicinesByDrugId(drugB))
                    .isEqualTo(1);

        } finally {
            start.countDown();
            executor.shutdownNow();

            if (!executor.awaitTermination(30, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "동시 테스트 작업이 종료되지 않았습니다."
                );
            }
        }
    }

    @Test
void 이름미입력은_사용하지않는_기본이름을_생성한다() {
    var first = service.save(
            memberId, null, List.of(drugA));

    var second = service.save(
            memberId, "", List.of(drugB));

    var third = service.save(
            memberId, "   ", List.of(drugA, drugB));

    assertThat(first.combination().getName())
            .isEqualTo("복용약 1");

    assertThat(second.combination().getName())
            .isEqualTo("복용약 2");

    assertThat(third.combination().getName())
            .isEqualTo("복용약 3");
}

@Test
void 직접입력한_기본형식의_이름도_피해서_생성한다() {
    service.save(
            memberId, "복용약 1", List.of(drugA));

    var result = service.save(
            memberId, null, List.of(drugB));

    assertThat(result.combination().getName())
            .isEqualTo("복용약 2");
}

@Test
void 자동생성된_이름을_직접입력하면_이름중복으로_거절한다() {
    service.save(
            memberId, null, List.of(drugA));

    var error = assertThrows(
            SavedCombinationService.DuplicateCombinationException.class,
            () -> service.save(
                    memberId, "복용약 1", List.of(drugB))
    );

    assertThat(error.getKind())
            .isEqualTo(SavedCombinationService.DuplicateKind.NAME);

    assertThat(combinations.findAllByMemberId(memberId))
            .hasSize(1);
}

@Test
void 이름없이_동일구성을_재요청하면_기존결과를_반환한다() {
    var first = service.save(
            memberId, null, List.of(drugA));

    var second = service.save(
            memberId, "", List.of(drugA));

    assertThat(second.alreadySaved()).isTrue();

    assertThat(second.combination().getId())
            .isEqualTo(first.combination().getId());

    assertThat(second.combination().getName())
            .isEqualTo("복용약 1");

    assertThat(combinations.findAllByMemberId(memberId))
            .hasSize(1);
}

    // 운영 Mapper를 변경하지 않기 위한 테스트 전용 MyBatis Mapper
    @Mapper
    public interface ServiceTestMapper {

        @Select("""
                SELECT COUNT(*)
                FROM saved_combination_medicine
                WHERE drug_id = #{drugId}
                """)
        int countMedicinesByDrugId(
                @Param("drugId") String drugId
        );

        @Delete("""
                DELETE FROM drug
                WHERE item_seq = #{drugId}
                """)
        int deleteDrug(
                @Param("drugId") String drugId
        );
    }
}