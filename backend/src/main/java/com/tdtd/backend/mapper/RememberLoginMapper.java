package com.tdtd.backend.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface RememberLoginMapper {

    int insert(
            @Param("tokenHash") String tokenHash,
            @Param("memberId") long memberId,
            @Param("days") int days
    );

    Long findMemberId(@Param("tokenHash") String tokenHash);

    int deleteByTokenHash(@Param("tokenHash") String tokenHash);
}