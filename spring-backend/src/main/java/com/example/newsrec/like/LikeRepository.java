package com.example.newsrec.like;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LikeRepository extends MongoRepository<Like, String> {
    boolean existsByUserIdAndTargetTypeAndTargetId(String userId, String targetType, String targetId);
    Optional<Like> findByUserIdAndTargetTypeAndTargetId(String userId, String targetType, String targetId);
    long countByTargetTypeAndTargetId(String targetType, String targetId);
    List<Like> findByUserIdAndTargetTypeAndTargetIdIn(String userId, String targetType, Collection<String> targetIds);
}

