package com.example.newsrec.post;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;

public interface PostRepository extends MongoRepository<Post, String> {
    Page<Post> findByVisibilityOrderByCreatedAtDesc(String visibility, Pageable pageable);
    Page<Post> findByAuthorIdOrderByCreatedAtDesc(String authorId, Pageable pageable);
    Page<Post> findByAuthorIdAndVisibilityOrderByCreatedAtDesc(String authorId, String visibility, Pageable pageable);
    Page<Post> findByAuthorIdInOrderByCreatedAtDesc(Collection<String> authorIds, Pageable pageable);
}

