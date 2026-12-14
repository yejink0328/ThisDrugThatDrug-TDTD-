//로그인 서비스

package com.tdtd.backend.service;

import com.tdtd.backend.client.KakaoAuthClient;
import com.tdtd.backend.domain.Member;
import com.tdtd.backend.mapper.MemberMapper;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final KakaoAuthClient kakaoClient;
    private final MemberMapper memberMapper;

    public AuthService(
            KakaoAuthClient kakaoClient,
            MemberMapper memberMapper) {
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

    @Transactional
    public void withdraw(Long memberId) {
        Member member = memberMapper.findByIdForUpdate(memberId);
        if (member == null) return;

        if (member.kakaoId() != null) {
            if (!kakaoClient.hasAdminKey()) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Withdrawal is not configured");
            }
            try {
                kakaoClient.unlink(member.kakaoId());
            } catch (RestClientException | IllegalStateException e) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Kakao unlink failed");
            }
        }
        if (memberMapper.deleteById(memberId) != 1) {
            throw new IllegalStateException("Member deletion failed");
        }
    }

    public Member findMember(Long memberId) {
        return memberMapper.findById(memberId);
    }
}