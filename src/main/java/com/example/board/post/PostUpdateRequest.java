package com.example.board.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 게시글 수정 요청. 제목과 본문만 바꿀 수 있다. 작성자와 작성시각은 수정 대상이 아니다.
 */
record PostUpdateRequest(
        @NotBlank(message = "제목은 공백일 수 없습니다") @Size(max = 100, message = "제목은 100자를 넘을 수 없습니다") String title,
        @NotBlank(message = "본문은 공백일 수 없습니다") @Size(max = 5000, message = "본문은 5000자를 넘을 수 없습니다") String content) {
}
