package com.tdtd.backend.domain;

/** 병용금기에 걸린 기존 약과 그 근거. */
public record ContraHit(String existingItemSeq, String newIngredient, String existingIngredient, String reason) {}