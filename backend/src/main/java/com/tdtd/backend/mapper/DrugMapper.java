package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Drug;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DrugMapper {
    /** 새 약이면 추가, 이미 있으면 이름과 적재 시각을 갱신한다. */
    int upsert(@Param("itemSeq") String itemSeq, @Param("itemName") String itemName);

    Drug findByItemSeq(@Param("itemSeq") String itemSeq);

    /** 약 이름에 keyword 가 들어간 약. 이름이 keyword 로 시작하는 약을 먼저 돌려준다. */
    List<Drug> search(@Param("keyword") String keyword, @Param("limit") int limit);

    /** 요청한 ID들의 약 (순서는 보장하지 않는다). */
    List<Drug> findByItemSeqs(@Param("itemSeqs") List<String> itemSeqs);
    
    int count();
}