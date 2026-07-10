package com.example.board.post;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 게시판 REST 엔드포인트. 도메인({@link Post})을 직접 노출하지 않고 DTO로만 변환해 응답한다.
 */
@RestController
@RequestMapping("/posts")
class PostController {

    private final PostService postService;

    PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    ResponseEntity<PostResponse> create(@Valid @RequestBody PostRequest request) {
        Post created = postService.create(request);
        return ResponseEntity.created(URI.create("/posts/" + created.id())).body(PostResponse.from(created));
    }

    @GetMapping
    List<PostResponse> findAll() {
        return postService.findAll().stream().map(PostResponse::from).toList();
    }

    @GetMapping("/{id}")
    PostResponse findById(@PathVariable Long id) {
        return PostResponse.from(postService.findById(id));
    }

    @PutMapping("/{id}")
    PostResponse update(@PathVariable Long id, @Valid @RequestBody PostUpdateRequest request) {
        return PostResponse.from(postService.update(id, request));
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> delete(@PathVariable Long id) {
        postService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
