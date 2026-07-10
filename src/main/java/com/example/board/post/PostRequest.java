package com.example.board.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 게시글 작성 요청. {@code id}·{@code createdAt}은 서버가 채우므로 요청에 포함하지 않는다.
 */
record PostRequest(
        @NotBlank(message = "제목은 공백일 수 없습니다") @Size(max = 100, message = "제목은 100자를 넘을 수 없습니다") String title,
        @NotBlank(message = "작성자는 공백일 수 없습니다") String author,
        @NotBlank(message = "본문은 공백일 수 없습니다") @Size(max = 5000, message = "본문은 5000자를 넘을 수 없습니다") String content) {
}
