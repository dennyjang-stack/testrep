package com.example.board.post;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

/**
 * 인메모리({@link ConcurrentHashMap}) 게시글 저장소.
 * id가 없는 {@link Post}를 저장하면 새 id를 발급하고, id가 있으면 그대로 덮어쓴다(수정).
 * 클라이언트가 id를 직접 지정할 수 없다.
 */
@Repository
class PostRepository {

    private final Map<Long, Post> posts = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    Post save(Post post) {
        if (post.id() == null) {
            long newId = sequence.incrementAndGet();
            Post toSave = new Post(newId, post.title(), post.author(), post.content(), post.createdAt(), post.updatedAt());
            posts.put(newId, toSave);
            return toSave;
        }
        posts.put(post.id(), post);
        return post;
    }

    Optional<Post> findById(Long id) {
        return Optional.ofNullable(posts.get(id));
    }

    List<Post> findAll() {
        return new ArrayList<>(posts.values());
    }

    boolean deleteById(Long id) {
        return posts.remove(id) != null;
    }
}
