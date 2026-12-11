package com.tdtd.backend.mapper;

import com.tdtd.backend.domain.Ingredient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface IngredientMapper {
    /** 이미 있으면 그대로 둔다(대표명은 처음 값 유지). */
    int upsert(@Param("code") String code, @Param("nameKor") String nameKor);

    Ingredient findByCode(@Param("code") String code);

    int count();
}