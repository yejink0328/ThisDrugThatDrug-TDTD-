package com.tdtd.backend.domain;

/** 표기 사전에 없어 DUR 규칙으로 확인하지 못한 성분. */
public record UnmappedIngredient(String itemSeq, String ingredientName) {}