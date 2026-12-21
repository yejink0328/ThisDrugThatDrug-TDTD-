package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.SavedCombination;
import com.tdtd.backend.domain.SavedMedicine;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SavedCombinationMapper {

    int insert(SavedCombination combination);

    int insertMedicine(
            @Param("combinationId") Long combinationId,
            @Param("medicine") SavedMedicine medicine
    );

    List<SavedCombination> findAllByMemberId(
            @Param("memberId") Long memberId
    );
    //다른 회원의 조합에 접근하지 못하도록 memberId 도 받는다 -> 필요한가..?

    SavedCombination findById(
            @Param("memberId") Long memberId,
            @Param("id") Long id
    );

    List<SavedMedicine> findMedicines(
            @Param("memberId") Long memberId,
            @Param("id") Long id
    );

    int countByName(
            @Param("memberId") Long memberId,
            @Param("name") String name
    );

    SavedCombination findSameComposition(
            @Param("memberId") Long memberId,
            @Param("drugIds") List<String> drugIds,
            @Param("count") int count
    );

    int deleteById(
            @Param("memberId") Long memberId,
            @Param("id") Long id
    );
}