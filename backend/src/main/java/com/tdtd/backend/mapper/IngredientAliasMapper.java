package com.tdtd.backend.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IngredientAliasMapper {
    int upsert(@Param("aliasName") String aliasName,
               @Param("code") String code,
               @Param("materialCode") String materialCode);

    /** 표기 -> 성분코드. 없으면 null. */
    String findCodeByName(@Param("aliasName") String aliasName);

    /** 같은 표기가 다른 코드로 이미 들어 있는지 (결과가 있으면 충돌). */
    List<String> findConflictCodes(@Param("aliasName") String aliasName, @Param("code") String code);

    int count();
}