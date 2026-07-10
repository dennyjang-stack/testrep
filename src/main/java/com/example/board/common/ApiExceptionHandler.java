package com.example.board.common;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.board.post.PostNotFoundException;

/**
 * 모든 예외를 {@link ErrorResponse}로 변환하는 단일 지점. 컨트롤러는 try/catch로
 * 상태 코드를 만들지 않고, 도메인 예외를 던지기만 한다.
 */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(PostNotFoundException.class)
    ResponseEntity<ErrorResponse> handleNotFound(PostNotFoundException ex) {
        ErrorResponse body = new ErrorResponse(Instant.now(), HttpStatus.NOT_FOUND.value(), ex.getMessage(), List.of());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldErrorDetail> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> new FieldErrorDetail(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();
        ErrorResponse body = new ErrorResponse(
                Instant.now(), HttpStatus.BAD_REQUEST.value(), "요청 값이 올바르지 않습니다", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
