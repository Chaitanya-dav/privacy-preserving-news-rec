package com.example.newsrec.like;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "likes")
@CompoundIndex(name = "user_target_like_uq", def = "{'userId': 1, 'targetType': 1, 'targetId': 1}", unique = true)
@CompoundIndex(name = "target_like_idx", def = "{'targetType': 1, 'targetId': 1}")
public class Like {

    @Id
    private String id;

    private String userId;
    private String targetType; // POST or NEWS
    private String targetId;
    private Instant createdAt = Instant.now();

    public Like() {}

    public Like(String userId, String targetType, String targetId) {
        this.userId = userId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.createdAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }
    public String getTargetId() { return targetId; }
    public void setTargetId(String targetId) { this.targetId = targetId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

