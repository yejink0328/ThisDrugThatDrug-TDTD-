//로그인 서비스

package com.tdtd.backend.service;

import com.tdtd.backend.client.KakaoAuthClient;
import com.tdtd.backend.domain.Member;
import com.tdtd.backend.mapper.MemberMapper;

import org.springframework.stereotype.Service;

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

    public Member findMember(Long memberId) {
        return memberMapper.findById(memberId);
    }
}