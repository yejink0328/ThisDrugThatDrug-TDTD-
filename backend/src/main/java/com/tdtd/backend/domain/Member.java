//회원 조회코드
package com.tdtd.backend.domain;

// 서비스 회원 정보
public record Member(Long id, Long kakaoId, String displayName) {
    
}