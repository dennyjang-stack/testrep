package com.example.board.post;

import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

/**
 * 게시글 비즈니스 로직. id·시간 발급을 담당하며, 목록은 최신순(createdAt 내림차순,
 * 동일 시각이면 id 내림차순)으로 정렬해 반환한다.
 */
@Service
class PostService {

    private final PostRepository postRepository;
    private final Clock clock;

    PostService(PostRepository postRepository, Clock clock) {
        this.postRepository = postRepository;
        this.clock = clock;
    }

    Post create(PostRequest request) {
        Instant now = Instant.now(clock);
        Post draft = new Post(null, request.title(), request.author(), request.content(), now, now);
        return postRepository.save(draft);
    }

    List<Post> findAll() {
        return postRepository.findAll().stream()
                .sorted(Comparator.comparing(Post::createdAt).thenComparing(Post::id).reversed())
                .toList();
    }

    Post findById(Long id) {
        return postRepository.findById(id).orElseThrow(() -> new PostNotFoundException(id));
    }

    Post update(Long id, PostUpdateRequest request) {
        Post existing = findById(id);
        Instant now = Instant.now(clock);
        Post updated = existing.withUpdate(request.title(), request.content(), now);
        return postRepository.save(updated);
    }

    void delete(Long id) {
        findById(id);
        postRepository.deleteById(id);
    }
}
