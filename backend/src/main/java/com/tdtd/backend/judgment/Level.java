package com.tdtd.backend.judgment;

/** 판정 단계. code 는 프런트 data/rules.js 의 LEVELS 키와 같다. */
public enum Level {
    NONE("ok", 0),
    INFO("ca", 1),
    CAUTION("wn", 2),
    DANGER("dg", 3);

    private final String code;
    private final int rank;

    Level(String code, int rank) {
        this.code = code;
        this.rank = rank;
    }

    public String code() {
        return code;
    }

    public int rank() {
        return rank;
    }

    public static Level ofCode(String code) {
        for (Level l : values()) {
            if (l.code.equals(code)) {
                return l;
            }
        }
        throw new IllegalArgumentException("알 수 없는 레벨: " + code);
    }
}