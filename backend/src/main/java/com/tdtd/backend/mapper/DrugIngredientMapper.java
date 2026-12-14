package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.DrugIngredient;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface DrugIngredientMapper {
    /** 약을 다시 적재할 때 먼저 지운다. */
    int deleteByItemSeq(@Param("itemSeq") String itemSeq);

    /** code 가 null 이면 UNMAPPED, 아니면 DICT 로 저장한다. */
    int insert(@Param("itemSeq") String itemSeq,
               @Param("ingredientName") String ingredientName,
               @Param("code") String code);

    List<DrugIngredient> findByItemSeq(@Param("itemSeq") String itemSeq);

    /** 여러 약의 성분을 한 번에 (약, 입력 순서대로). */
    List<DrugIngredient> findByItemSeqs(@Param("itemSeqs") List<String> itemSeqs);
    
    /** 코드를 못 찾은 성분 수 (사람이 검토할 대상). */
    int countUnmapped();
}