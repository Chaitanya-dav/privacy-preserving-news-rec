package com.example.newsrec.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class CommentDtos {
    private CommentDtos() {}

    public record CreateCommentRequest(
            @NotBlank String targetType,
            @NotBlank String targetId,
            @NotBlank(message = "Comment cannot be empty")
            @Size(min = 1, max = 1000, message = "Comment must be at most 1000 characters")
            String content
    ) {}

    public record UpdateCommentRequest(
            @NotBlank(message = "Comment cannot be empty")
            @Size(min = 1, max = 1000, message = "Comment must be at most 1000 characters")
            String content
    ) {}

    public record CommentResponse(
            String id,
            String targetType,
            String targetId,
            String authorId,
            String authorUsername,
            String authorName,
            String authorAvatarUrl,
            String content,
            boolean ownedByMe,
            Instant createdAt,
            Instant updatedAt
    ) {}
}

