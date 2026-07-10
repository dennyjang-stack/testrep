package com.example.board.post;

import java.time.Instant;

/**
 * 게시글 응답. 도메인({@link Post})을 컨트롤러 밖으로 노출하지 않기 위한 변환 대상.
 */
record PostResponse(Long id, String title, String author, String content, Instant createdAt, Instant updatedAt) {

    static PostResponse from(Post post) {
        return new PostResponse(post.id(), post.title(), post.author(), post.content(), post.createdAt(), post.updatedAt());
    }
}
