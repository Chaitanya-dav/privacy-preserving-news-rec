package com.example.newsrec.privacy;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "reading_interactions")
@CompoundIndex(name = "user_interaction_created_idx", def = "{'userId': 1, 'createdAt': -1}")
public class ReadingInteraction {

    @Id
    private String id;

    private String userId;
    private String newsId;
    private String category;
    private String interactionType; // VIEW, CLICK, LIKE, BOOKMARK

    @Indexed(expireAfter = "30d")
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getNewsId() { return newsId; }
    public void setNewsId(String newsId) { this.newsId = newsId; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getInteractionType() { return interactionType; }
    public void setInteractionType(String interactionType) { this.interactionType = interactionType; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}

