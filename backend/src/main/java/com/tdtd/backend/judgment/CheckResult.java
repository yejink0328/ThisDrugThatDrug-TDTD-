package com.tdtd.backend.judgment;

import java.util.List;

public record CheckResult(String highestLevel, List<PairResult> pairs, List<String> unknownIds) {

    /** 먹는 약 하나와 새 약의 판정. medicine 에는 id 만 담고, 이름은 프런트가 붙인다. */
    public record PairResult(Medicine medicine, String level, String message, List<Finding> findings) {}

    public record Medicine(String id) {}

    /** 판정의 근거 하나. type 에 따라 쓰는 필드가 다르고 나머지는 null. */
    public record Finding(String type, String level, String message,
                          String newIngredient, String withIngredient, String reason,
                          String matchBy, String groupName, List<String> ingredients) {}
}