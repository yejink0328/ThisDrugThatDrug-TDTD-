// 회원 조회 코드
package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Member;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

    void upsertKakaoMember(@Param("kakaoId") Long kakaoId);

    Member findByKakaoId(@Param("kakaoId") Long kakaoId);

    Member findById(@Param("id") Long id);
}