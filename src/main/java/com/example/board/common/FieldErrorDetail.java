package com.example.board.common;

/**
 * 검증 실패 항목 하나. 어떤 필드가 왜 틀렸는지를 담는다.
 */
record FieldErrorDetail(String field, String reason) {
}
