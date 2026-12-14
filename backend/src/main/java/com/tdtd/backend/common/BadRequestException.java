package com.tdtd.backend.common;

/** 잘못된 요청 값. 400 으로 바꿔 보낸다. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}