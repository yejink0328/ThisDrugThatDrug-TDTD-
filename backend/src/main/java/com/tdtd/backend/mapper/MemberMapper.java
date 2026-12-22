// 회원 조회 코드
package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Member;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface MemberMapper {

    void upsertKakaoMember(@Param("kakaoId") Long kakaoId);

    Member findByKakaoId(@Param("kakaoId") Long kakaoId);

    Member findById(@Param("id") Long id);

    Member findByIdForUpdate(@Param("id") Long id);

    int updateDisplayName(@Param("id") Long id, @Param("displayName") String displayName);

    Member lockForWithdrawal(@Param("id") Long id);

    @Select("SELECT unlinked FROM member_withdrawal WHERE member_id = #{id} FOR UPDATE")
    Boolean withdrawalState(@Param("id") Long id);

    @Insert("INSERT INTO member_withdrawal(member_id, retry_at) VALUES (#{id}, NOW() + INTERVAL 1 MINUTE)")
    void enqueueWithdrawal(@Param("id") Long id);

    @Update("UPDATE member_withdrawal SET unlinked = TRUE WHERE member_id = #{id}")
    void markUnlinked(@Param("id") Long id);

    @Update("UPDATE member_withdrawal SET retry_at = NOW() + INTERVAL 5 MINUTE WHERE member_id = #{id}")
    void deferWithdrawal(@Param("id") Long id);

    @Select("SELECT member_id FROM member_withdrawal WHERE retry_at <= NOW() ORDER BY retry_at LIMIT 20")
    List<Long> dueWithdrawals();

    int deleteById(@Param("id") Long id);
}