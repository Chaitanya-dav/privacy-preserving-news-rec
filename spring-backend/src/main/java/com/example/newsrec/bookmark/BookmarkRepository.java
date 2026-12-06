package com.example.newsrec.bookmark;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface BookmarkRepository extends MongoRepository<Bookmark, String> {
    Page<Bookmark> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    Optional<Bookmark> findByUserIdAndNewsId(String userId, String newsId);
    boolean existsByUserIdAndNewsId(String userId, String newsId);
    List<Bookmark> findByUserId(String userId);
}

