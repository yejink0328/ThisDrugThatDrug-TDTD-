//회원 조회 코드
package com.tdtd.backend.dto.auth;

// 화면에 표시할 회원 번호
public record LoginMemberResponse(Long memberId, String kakaoId, String displayName) {
    
}