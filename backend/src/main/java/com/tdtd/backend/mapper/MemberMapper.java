package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Member;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

    void upsertKakaoMember(@Param("kakaoId") Long kakaoId);

    Member findByKakaoId(@Param("kakaoId") Long kakaoId);

    Member findById(@Param("id") Long id);

    Member findByIdForUpdate(@Param("id") Long id);

    int updateDisplayName(@Param("id") Long id,
                          @Param("displayName") String displayName);

    Member lockForWithdrawal(@Param("id") Long id);

    Boolean withdrawalState(@Param("id") Long id);

    void enqueueWithdrawal(@Param("id") Long id);

    void markUnlinked(@Param("id") Long id);

    void deferWithdrawal(@Param("id") Long id);

    List<Long> dueWithdrawals();

    int deleteById(@Param("id") Long id);
}