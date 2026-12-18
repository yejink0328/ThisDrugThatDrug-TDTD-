package com.tdtd.backend.domain;

public record SavedMedicine(
        String drugId,
        String name,
        String ingredient,
        int sortOrder //사용자가 선택한 표시 순서를 보존
) {}