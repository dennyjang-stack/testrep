package com.example.board.post;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link PostRepository} 단위 테스트. id 발급과 {@link java.util.Optional} 반환을 검증한다.
 */
class PostRepositoryTest {

    private final PostRepository postRepository = new PostRepository();

    @Test
    @DisplayName("id가 없는 글을 저장하면 새 id가 발급된다")
    void save_assigns_new_id_when_absent() {
        // given
        Instant now = Instant.parse("2026-07-10T00:00:00Z");
        Post draft = new Post(null, "제목", "작성자", "본문", now, now);

        // when
        Post saved = postRepository.save(draft);

        // then
        assertThat(saved.id()).isNotNull();
    }

    @Test
    @DisplayName("존재하지 않는 id로 조회하면 빈 Optional을 반환한다")
    void find_by_id_returns_empty_when_absent() {
        // when
        var result = postRepository.findById(999L);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("저장된 글이 없으면 빈 목록을 반환한다")
    void find_all_returns_empty_list_when_no_posts() {
        // when
        var result = postRepository.findAll();

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("존재하지 않는 id를 삭제하면 false를 반환한다")
    void delete_by_id_returns_false_when_absent() {
        // when
        boolean deleted = postRepository.deleteById(999L);

        // then
        assertThat(deleted).isFalse();
    }
}
