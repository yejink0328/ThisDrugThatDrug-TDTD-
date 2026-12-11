package com.tdtd.backend.domain;

import java.time.LocalDate;

public record Contraindication(String ingredientA, String ingredientB, String reason, LocalDate noticeDate) {}