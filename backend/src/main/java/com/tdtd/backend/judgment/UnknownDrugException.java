package com.tdtd.backend.judgment;

/** 새로 추가하려는 약이 DB에 없을 때. (7-3 에서 404 로 바꿔 보낸다) */
public class UnknownDrugException extends RuntimeException {
    public UnknownDrugException(String itemSeq) {
        super("DB에 없는 약입니다: " + itemSeq);
    }
}