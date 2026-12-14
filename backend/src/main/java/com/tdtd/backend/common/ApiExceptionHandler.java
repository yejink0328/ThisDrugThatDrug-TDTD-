package com.tdtd.backend.common;

import com.tdtd.backend.judgment.UnknownDrugException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 오류를 { "message": "..." } 모양으로 돌려준다. 내부 정보(스택 등)는 담지 않는다. */
@RestControllerAdvice
public class ApiExceptionHandler {

    public record ErrorBody(String message) {}

    @ExceptionHandler(UnknownDrugException.class)
    public ResponseEntity<ErrorBody> unknownDrug(UnknownDrugException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(new ErrorBody("저장된 정보에 없는 약이에요."));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorBody> badRequest(BadRequestException e) {
        return ResponseEntity.badRequest().body(new ErrorBody(e.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorBody> invalidBody(Exception e) {
        return ResponseEntity.badRequest().body(new ErrorBody("요청 형식이 올바르지 않아요."));
    }
}