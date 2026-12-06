package com.example.newsrec.privacy;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface ReadingInteractionRepository extends MongoRepository<ReadingInteraction, String> {
    List<ReadingInteraction> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    long countByUserId(String userId);
    void deleteByUserId(String userId);
}

