package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.ContraHit;
import com.tdtd.backend.domain.EfficacyHit;
import com.tdtd.backend.domain.IngredientDupHit;
import com.tdtd.backend.domain.UnmappedIngredient;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 판정에 쓰는 조회 모음. existingIds 는 비어 있지 않아야 한다(호출하는 쪽에서 확인). */
@Mapper
public interface JudgmentMapper {

    List<ContraHit> findContraindications(@Param("newId") String newId,
                                          @Param("existingIds") List<String> existingIds);

    List<IngredientDupHit> findIngredientDuplicates(@Param("newId") String newId,
                                                    @Param("existingIds") List<String> existingIds);

    List<EfficacyHit> findEfficacyDuplicates(@Param("newId") String newId,
                                             @Param("existingIds") List<String> existingIds);

    /** 주어진 약들(새 약 + 기존 약) 중 사전에 없는 성분. */
    List<UnmappedIngredient> findUnmapped(@Param("itemSeqs") List<String> itemSeqs);

    /** 주어진 약들 중 성분이 하나도 저장되지 않은 약의 ID. (API가 성분을 주지 않은 약) */
    List<String> findWithoutIngredients(@Param("itemSeqs") List<String> itemSeqs);

    /** 주어진 ID 중 DB에 있는 약의 ID. */
    List<String> findKnownIds(@Param("itemSeqs") List<String> itemSeqs);
}