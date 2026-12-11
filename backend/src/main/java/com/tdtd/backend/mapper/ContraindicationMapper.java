package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Contraindication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ContraindicationMapper {
    int deleteAll();

    /** a, b 순서는 상관없다. 같은 쌍이면 사유를 ' / ' 로 이어 붙인다. noticeDate 는 'yyyyMMdd' 문자열(null 가능). */
    int upsert(@Param("a") String a,
               @Param("b") String b,
               @Param("reason") String reason,
               @Param("noticeDate") String noticeDate);

    Contraindication findByPair(@Param("a") String a, @Param("b") String b);

    int count();
}