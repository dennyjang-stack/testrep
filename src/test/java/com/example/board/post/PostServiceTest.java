package com.example.board.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@link PostService} 순수 단위 테스트. 스프링 컨텍스트 없이, 고정 {@link Clock}으로
 * 시간 관련 인수 조건(정렬·updatedAt 갱신)을 결정적으로 검증한다.
 */
class PostServiceTest {

    private final PostRepository postRepository = new PostRepository();

    private PostService serviceAt(Instant instant) {
        return new PostService(postRepository, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("글을 작성하면 id와 createdAt·updatedAt이 서버에 의해 채워진다")
    void create_post_fills_id_and_created_at() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));
        PostRequest request = new PostRequest("제목", "작성자", "본문");

        // when
        Post created = postService.create(request);

        // then
        assertThat(created.id()).isNotNull();
        assertThat(created.title()).isEqualTo("제목");
        assertThat(created.author()).isEqualTo("작성자");
        assertThat(created.content()).isEqualTo("본문");
        assertThat(created.createdAt()).isEqualTo(Instant.parse("2026-07-10T00:00:00Z"));
        assertThat(created.updatedAt()).isEqualTo(created.createdAt());
    }

    @Test
    @DisplayName("글 목록은 작성시각 내림차순으로 정렬되어 반환된다")
    void find_all_sorts_by_created_at_descending() {
        // given
        Post older = serviceAt(Instant.parse("2026-07-01T00:00:00Z")).create(new PostRequest("오래된 글", "작성자", "본문"));
        Post newer = serviceAt(Instant.parse("2026-07-05T00:00:00Z")).create(new PostRequest("최신 글", "작성자", "본문"));

        // when
        List<Post> result = serviceAt(Instant.parse("2026-07-10T00:00:00Z")).findAll();

        // then
        assertThat(result).extracting(Post::id).containsExactly(newer.id(), older.id());
    }

    @Test
    @DisplayName("작성시각이 같으면 id 내림차순으로 정렬된다")
    void find_all_breaks_tie_by_id_descending() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));
        Post first = postService.create(new PostRequest("첫 글", "작성자", "본문"));
        Post second = postService.create(new PostRequest("두번째 글", "작성자", "본문"));

        // when
        List<Post> result = postService.findAll();

        // then
        assertThat(result).extracting(Post::id).containsExactly(second.id(), first.id());
    }

    @Test
    @DisplayName("작성된 글이 없으면 빈 목록을 반환한다")
    void find_all_returns_empty_list_when_no_posts() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));

        // when
        List<Post> result = postService.findAll();

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("id로 글을 조회하면 해당 글을 반환한다")
    void find_by_id_returns_post_when_exists() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));
        Post created = postService.create(new PostRequest("제목", "작성자", "본문"));

        // when
        Post found = postService.findById(created.id());

        // then
        assertThat(found).isEqualTo(created);
    }

    @Test
    @DisplayName("존재하지 않는 id로 조회하면 PostNotFoundException이 발생한다")
    void find_by_id_throws_when_not_found() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));

        // when & then
        assertThatThrownBy(() -> postService.findById(999L))
                .isInstanceOf(PostNotFoundException.class);
    }

    @Test
    @DisplayName("글을 수정하면 제목·본문만 바뀌고 작성자·작성시각은 그대로, 수정시각은 갱신된다")
    void update_changes_title_and_content_but_keeps_author_and_created_at() {
        // given
        Post created = serviceAt(Instant.parse("2026-07-01T00:00:00Z")).create(new PostRequest("원제목", "작성자", "원본문"));
        PostService updater = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));

        // when
        Post updated = updater.update(created.id(), new PostUpdateRequest("새제목", "새본문"));

        // then
        assertThat(updated.title()).isEqualTo("새제목");
        assertThat(updated.content()).isEqualTo("새본문");
        assertThat(updated.author()).isEqualTo("작성자");
        assertThat(updated.createdAt()).isEqualTo(created.createdAt());
        assertThat(updated.updatedAt()).isEqualTo(Instant.parse("2026-07-10T00:00:00Z"));
    }

    @Test
    @DisplayName("존재하지 않는 id를 수정하려 하면 PostNotFoundException이 발생한다")
    void update_throws_when_not_found() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));

        // when & then
        assertThatThrownBy(() -> postService.update(999L, new PostUpdateRequest("제목", "본문")))
                .isInstanceOf(PostNotFoundException.class);
    }

    @Test
    @DisplayName("글을 삭제하면 이후 조회 시 존재하지 않는다")
    void delete_removes_post() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));
        Post created = postService.create(new PostRequest("제목", "작성자", "본문"));

        // when
        postService.delete(created.id());

        // then
        assertThatThrownBy(() -> postService.findById(created.id()))
                .isInstanceOf(PostNotFoundException.class);
    }

    @Test
    @DisplayName("존재하지 않는 id를 삭제하려 하면 PostNotFoundException이 발생한다")
    void delete_throws_when_not_found() {
        // given
        PostService postService = serviceAt(Instant.parse("2026-07-10T00:00:00Z"));

        // when & then
        assertThatThrownBy(() -> postService.delete(999L))
                .isInstanceOf(PostNotFoundException.class);
    }
}
