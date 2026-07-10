package com.example.board.post;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * {@link PostController} 웹 계층 테스트. {@link PostService}는 목(mock)으로 대체하고
 * 상태 코드·헤더·응답 스키마·검증 실패 매핑을 검증한다.
 */
@WebMvcTest(PostController.class)
class PostControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostService postService;

    private static final Instant FIXED_TIME = Instant.parse("2026-07-10T00:00:00Z");

    private Post samplePost(Long id) {
        return new Post(id, "제목", "작성자", "본문", FIXED_TIME, FIXED_TIME);
    }

    @Test
    @DisplayName("유효한 요청으로 글을 작성하면 201과 Location 헤더, id·createdAt이 반환된다")
    void create_post_returns_201_with_location_and_body() throws Exception {
        // given
        given(postService.create(any(PostRequest.class))).willReturn(samplePost(1L));

        // when & then
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"제목","author":"작성자","content":"본문"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/posts/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.createdAt").value("2026-07-10T00:00:00Z"));
    }

    @Test
    @DisplayName("제목이 공백이면 글 작성은 400과 사유를 반환한다")
    void create_post_with_blank_title_returns_400() throws Exception {
        // when & then
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  ","author":"작성자","content":"본문"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[?(@.field == 'title')]").exists());
    }

    @Test
    @DisplayName("본문이 공백이면 글 작성은 400과 사유를 반환한다")
    void create_post_with_blank_content_returns_400() throws Exception {
        // when & then
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"제목","author":"작성자","content":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'content')]").exists());
    }

    @Test
    @DisplayName("제목이 100자를 넘으면 글 작성은 400을 반환한다")
    void create_post_with_title_over_100_chars_returns_400() throws Exception {
        // given
        String tooLongTitle = "가".repeat(101);

        // when & then
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + tooLongTitle + "\",\"author\":\"작성자\",\"content\":\"본문\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'title')]").exists());
    }

    @Test
    @DisplayName("본문이 5000자를 넘으면 글 작성은 400을 반환한다")
    void create_post_with_content_over_5000_chars_returns_400() throws Exception {
        // given
        String tooLongContent = "가".repeat(5001);

        // when & then
        mockMvc.perform(post("/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"제목\",\"author\":\"작성자\",\"content\":\"" + tooLongContent + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'content')]").exists());
    }

    @Test
    @DisplayName("글 목록은 200과 함께 서비스가 반환한 순서 그대로 내려간다")
    void find_all_returns_200_with_posts_in_service_order() throws Exception {
        // given
        given(postService.findAll()).willReturn(List.of(samplePost(2L), samplePost(1L)));

        // when & then
        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2))
                .andExpect(jsonPath("$[1].id").value(1));
    }

    @Test
    @DisplayName("글이 하나도 없으면 200과 빈 배열을 반환한다")
    void find_all_returns_empty_array_when_no_posts() throws Exception {
        // given
        given(postService.findAll()).willReturn(List.of());

        // when & then
        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @DisplayName("존재하는 id로 단건 조회하면 200과 글을 반환한다")
    void find_by_id_returns_200_when_exists() throws Exception {
        // given
        given(postService.findById(1L)).willReturn(samplePost(1L));

        // when & then
        mockMvc.perform(get("/posts/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("존재하지 않는 id로 단건 조회하면 404와 통일된 에러 형식을 반환한다")
    void find_by_id_returns_404_when_not_found() throws Exception {
        // given
        willThrow(new PostNotFoundException(999L)).given(postService).findById(999L);

        // when & then
        mockMvc.perform(get("/posts/{id}", 999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("존재하는 글을 수정하면 200과 수정된 글을 반환하고, 작성자·작성시각은 그대로다")
    void update_post_returns_200_with_unchanged_author_and_created_at() throws Exception {
        // given
        Instant updatedAt = Instant.parse("2026-07-10T01:00:00Z");
        Post updated = new Post(1L, "새제목", "작성자", "새본문", FIXED_TIME, updatedAt);
        given(postService.update(eq(1L), any(PostUpdateRequest.class))).willReturn(updated);

        // when & then
        mockMvc.perform(put("/posts/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"새제목","content":"새본문"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("새제목"))
                .andExpect(jsonPath("$.content").value("새본문"))
                .andExpect(jsonPath("$.author").value("작성자"))
                .andExpect(jsonPath("$.createdAt").value("2026-07-10T00:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-07-10T01:00:00Z"));
    }

    @Test
    @DisplayName("존재하지 않는 글을 수정하려 하면 404를 반환한다")
    void update_post_returns_404_when_not_found() throws Exception {
        // given
        willThrow(new PostNotFoundException(999L)).given(postService).update(eq(999L), any(PostUpdateRequest.class));

        // when & then
        mockMvc.perform(put("/posts/{id}", 999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"제목","content":"본문"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("수정 요청의 제목이 공백이면 400을 반환한다")
    void update_post_with_blank_title_returns_400() throws Exception {
        // when & then
        mockMvc.perform(put("/posts/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  ","content":"본문"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'title')]").exists());
    }

    @Test
    @DisplayName("수정 요청의 본문이 공백이면 400을 반환한다")
    void update_post_with_blank_content_returns_400() throws Exception {
        // when & then
        mockMvc.perform(put("/posts/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"제목","content":"   "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'content')]").exists());
    }

    @Test
    @DisplayName("수정 요청의 제목이 100자를 넘으면 400을 반환한다")
    void update_post_with_title_over_100_chars_returns_400() throws Exception {
        // given
        String tooLongTitle = "가".repeat(101);

        // when & then
        mockMvc.perform(put("/posts/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + tooLongTitle + "\",\"content\":\"본문\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'title')]").exists());
    }

    @Test
    @DisplayName("수정 요청의 본문이 5000자를 넘으면 400을 반환한다")
    void update_post_with_content_over_5000_chars_returns_400() throws Exception {
        // given
        String tooLongContent = "가".repeat(5001);

        // when & then
        mockMvc.perform(put("/posts/{id}", 1L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"제목\",\"content\":\"" + tooLongContent + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field == 'content')]").exists());
    }

    @Test
    @DisplayName("존재하는 글을 삭제하면 204를 반환한다")
    void delete_post_returns_204_when_exists() throws Exception {
        // when & then
        mockMvc.perform(delete("/posts/{id}", 1L))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("존재하지 않는 글을 삭제하려 하면 404를 반환한다")
    void delete_post_returns_404_when_not_found() throws Exception {
        // given
        willThrow(new PostNotFoundException(999L)).given(postService).delete(999L);

        // when & then
        mockMvc.perform(delete("/posts/{id}", 999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("응답의 시간 값은 ISO-8601(UTC) 문자열로 직렬화된다")
    void time_fields_are_serialized_as_iso8601_utc_string() throws Exception {
        // given
        given(postService.findById(1L)).willReturn(samplePost(1L));

        // when & then
        mockMvc.perform(get("/posts/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdAt").value("2026-07-10T00:00:00Z"))
                .andExpect(jsonPath("$.updatedAt").value("2026-07-10T00:00:00Z"));

        assertThat(FIXED_TIME.toString()).matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z");
    }
}
