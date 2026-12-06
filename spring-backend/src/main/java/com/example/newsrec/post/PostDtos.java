package com.example.newsrec.post;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class PostDtos {
    private PostDtos() {}

    public record CreatePostRequest(
            @NotBlank(message = "Post caption is required")
            @Size(min = 1, max = 2000, message = "Caption must be between 1 and 2000 characters")
            String caption,
            String imageUrl,
            String referencedNewsId,
            String visibility
    ) {}

    public record UpdatePostRequest(
            @NotBlank(message = "Post caption is required")
            @Size(min = 1, max = 2000, message = "Caption must be between 1 and 2000 characters")
            String caption,
            String imageUrl,
            String visibility
    ) {}

    public record ReferencedNewsSummary(
            String newsId,
            String title,
            String category,
            String imageUrl
    ) {}

    public record PostResponse(
            String id,
            String authorId,
            String authorUsername,
            String authorName,
            String authorAvatarUrl,
            String caption,
            String imageUrl,
            ReferencedNewsSummary referencedNews,
            String visibility,
            long likesCount,
            long commentsCount,
            boolean likedByMe,
            boolean ownedByMe,
            Instant createdAt,
            Instant updatedAt
    ) {}
}

