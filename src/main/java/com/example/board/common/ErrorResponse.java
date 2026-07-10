package com.example.board.common;

import java.time.Instant;
import java.util.List;

/**
 * 모든 에러 응답이 공유하는 통일된 형태. {@code errors}는 필드 검증 실패가 없으면 빈 배열이다.
 */
record ErrorResponse(Instant timestamp, int status, String message, List<FieldErrorDetail> errors) {
}
