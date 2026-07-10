package com.example.board.post;

import java.time.Instant;

/**
 * 게시글 도메인. 불변(immutable)으로 다루며, 수정 시 {@link #withUpdate(String, String, Instant)}로
 * 새 인스턴스를 만들어 저장한다. {@code author}·{@code createdAt}은 수정 시 그대로 승계된다.
 */
record Post(Long id, String title, String author, String content, Instant createdAt, Instant updatedAt) {

    /**
     * 제목·본문만 교체하고 작성자·작성시각은 그대로 승계한 새 인스턴스를 반환한다.
     */
    Post withUpdate(String newTitle, String newContent, Instant now) {
        return new Post(id, newTitle, author, newContent, createdAt, now);
    }
}
