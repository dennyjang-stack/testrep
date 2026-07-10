package com.example.board.post;

/**
 * 지정한 id의 게시글이 존재하지 않을 때 던지는 도메인 예외.
 * {@code common.ApiExceptionHandler}에서 404로 매핑되므로 패키지 밖에서 접근 가능해야 한다.
 */
public class PostNotFoundException extends RuntimeException {

    public PostNotFoundException(Long id) {
        super("게시글을 찾을 수 없습니다. id=" + id);
    }
}
