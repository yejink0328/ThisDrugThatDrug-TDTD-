package com.tdtd.backend.domain;

/** matchBy: CODE = 같은 성분코드, NAME = 코드는 없지만 이름이 같음(확인 필요). */
public record IngredientDupHit(String existingItemSeq, String ingredientName, String matchBy) {}