//로그인 서비스

package com.tdtd.backend.service;

import com.tdtd.backend.client.KakaoAuthClient;
import com.tdtd.backend.domain.Member;
import com.tdtd.backend.mapper.MemberMapper;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
@EnableScheduling
public class AuthService {

    private final KakaoAuthClient kakaoClient;
    private final MemberMapper memberMapper;

    private final TransactionTemplate tx;

    public AuthService(
            KakaoAuthClient kakaoClient,
            MemberMapper memberMapper, PlatformTransactionManager manager) {
        this.tx = new TransactionTemplate(manager);
        this.kakaoClient = kakaoClient;
        this.memberMapper = memberMapper;
    }

    // 카카오 인증 후 서비스 회원 조회·생성
    public Member login(String code) {
        Long kakaoId = kakaoClient.getKakaoId(code);

        memberMapper.upsertKakaoMember(kakaoId);

        Member member = memberMapper.findByKakaoId(kakaoId);

        if (member == null) {
            throw new IllegalStateException("회원 조회 실패");
        }

        return member;
    }

    @Transactional
    public Member changeDisplayName(Long memberId, String rawName) {
        String name = rawName == null ? "" : rawName.strip();
        if (name.isBlank() || name.length() > 30
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid display name");
        }

        Member member = memberMapper.findByIdForUpdate(memberId);
        if (member == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        memberMapper.updateDisplayName(memberId, name);
        return new Member(member.id(), member.kakaoId(), name);
    }

    // 처리 요청을 먼저 커밋해 외부 연동 실패나 재시작 후에도 탈퇴를 이어갑니다.
    public boolean withdraw(Long memberId) {
        tx.executeWithoutResult(status -> {
            Member member = memberMapper.lockForWithdrawal(memberId);
            if (member == null || memberMapper.withdrawalState(memberId) != null) return;
            if (member.kakaoId() != null && !kakaoClient.hasAdminKey()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Withdrawal is not configured");
            }
            memberMapper.enqueueWithdrawal(memberId);
        });
        return processWithdrawal(memberId);
    }

    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void retryWithdrawals() {
        memberMapper.dueWithdrawals().forEach(this::processWithdrawal);
    }

    private boolean processWithdrawal(Long id) {
        try {
            tx.executeWithoutResult(status -> {
                Member member = memberMapper.lockForWithdrawal(id);
                if (member == null || !Boolean.FALSE.equals(memberMapper.withdrawalState(id))) return;
                if (member.kakaoId() != null) kakaoClient.unlink(member.kakaoId());
                memberMapper.markUnlinked(id);
            });
            // DB 삭제가 실패해도 이미 완료한 카카오 연결 해제를 반복하지 않습니다.
            tx.executeWithoutResult(status -> {
                if (memberMapper.lockForWithdrawal(id) == null) return;
                if (!Boolean.TRUE.equals(memberMapper.withdrawalState(id)) || memberMapper.deleteById(id) != 1) {
                    throw new IllegalStateException("Member deletion failed");
                }
            });
            return true;
        } catch (RuntimeException failure) {
            org.slf4j.LoggerFactory.getLogger(AuthService.class)
                    .warn("Withdrawal deferred ({})", failure.getClass().getSimpleName());
            memberMapper.deferWithdrawal(id);
            return false;
        }
    }

    public Member findMember(Long memberId) {
        return memberMapper.findById(memberId);
    }
}