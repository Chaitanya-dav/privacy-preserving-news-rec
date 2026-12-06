package com.example.newsrec.follow;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface FollowRepository extends MongoRepository<Follow, String> {
    boolean existsByFollowerIdAndFollowingId(String followerId, String followingId);
    Optional<Follow> findByFollowerIdAndFollowingId(String followerId, String followingId);
    List<Follow> findByFollowerIdOrderByCreatedAtDesc(String followerId, Pageable pageable);
    List<Follow> findByFollowingIdOrderByCreatedAtDesc(String followingId, Pageable pageable);
    List<Follow> findByFollowerId(String followerId);
}

