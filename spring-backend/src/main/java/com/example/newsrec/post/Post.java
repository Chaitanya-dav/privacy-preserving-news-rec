package com.example.newsrec.post;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "posts")
@CompoundIndex(name = "author_created_idx", def = "{'authorId': 1, 'createdAt': -1}")
public class Post {

    @Id
    private String id;

    @Indexed
    private String authorId;
    private String authorUsername;
    private String authorName;
    private String authorAvatarUrl = "";

    private String caption;
    private String imageUrl = "";
    private String referencedNewsId = "";
    private String referencedNewsTitle = "";
    private String referencedNewsCategory = "";
    private String referencedNewsImageUrl = "";
    private String visibility = "PUBLIC"; // PUBLIC or FOLLOWERS

    private long likesCount = 0;
    private long commentsCount = 0;

    @Indexed
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getAuthorId() { return authorId; }
    public void setAuthorId(String authorId) { this.authorId = authorId; }
    public String getAuthorUsername() { return authorUsername; }
    public void setAuthorUsername(String authorUsername) { this.authorUsername = authorUsername; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getAuthorAvatarUrl() { return authorAvatarUrl; }
    public void setAuthorAvatarUrl(String authorAvatarUrl) { this.authorAvatarUrl = authorAvatarUrl; }
    public String getCaption() { return caption; }
    public void setCaption(String caption) { this.caption = caption; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getReferencedNewsId() { return referencedNewsId; }
    public void setReferencedNewsId(String referencedNewsId) { this.referencedNewsId = referencedNewsId; }
    public String getReferencedNewsTitle() { return referencedNewsTitle; }
    public void setReferencedNewsTitle(String referencedNewsTitle) { this.referencedNewsTitle = referencedNewsTitle; }
    public String getReferencedNewsCategory() { return referencedNewsCategory; }
    public void setReferencedNewsCategory(String referencedNewsCategory) { this.referencedNewsCategory = referencedNewsCategory; }
    public String getReferencedNewsImageUrl() { return referencedNewsImageUrl; }
    public void setReferencedNewsImageUrl(String referencedNewsImageUrl) { this.referencedNewsImageUrl = referencedNewsImageUrl; }
    public String getVisibility() { return visibility; }
    public void setVisibility(String visibility) { this.visibility = visibility; }
    public long getLikesCount() { return likesCount; }
    public void setLikesCount(long likesCount) { this.likesCount = likesCount; }
    public long getCommentsCount() { return commentsCount; }
    public void setCommentsCount(long commentsCount) { this.commentsCount = commentsCount; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

