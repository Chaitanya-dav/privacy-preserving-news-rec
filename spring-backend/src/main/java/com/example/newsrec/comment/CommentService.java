package com.example.newsrec.comment;

import com.example.newsrec.comment.CommentDtos.*;
import com.example.newsrec.common.ApiException;
import com.example.newsrec.common.PageResponse;
import com.example.newsrec.notification.NotificationService;
import com.example.newsrec.post.Post;
import com.example.newsrec.post.PostRepository;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    public CommentService(
            CommentRepository commentRepository,
            PostRepository postRepository,
            UserService userService,
            NotificationService notificationService
    ) {
        this.commentRepository = commentRepository;
        this.postRepository = postRepository;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    public PageResponse<CommentResponse> list(String targetType, String targetId, String viewerId, int page, int size) {
        String type = normalizeType(targetType);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Page<Comment> result = commentRepository.findByTargetTypeAndTargetIdOrderByCreatedAtDesc(
                type, targetId.trim(), PageRequest.of(safePage - 1, safeSize)
        );
        return PageResponse.of(
                result.getContent().stream().map(c -> toResponse(c, viewerId)).toList(),
                safePage, safeSize, result.getTotalElements()
        );
    }

    public CommentResponse create(String userId, CreateCommentRequest req) {
        String type = normalizeType(req.targetType());
        String targetId = req.targetId().trim();
        User author = userService.findByIdOrThrow(userId);

        Post targetPost = null;
        if ("POST".equals(type)) {
            targetPost = postRepository.findById(targetId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        }

        Comment comment = new Comment();
        comment.setTargetType(type);
        comment.setTargetId(targetId);
        comment.setAuthorId(author.getId());
        comment.setAuthorUsername(author.getUsername());
        comment.setAuthorName(author.getName());
        comment.setAuthorAvatarUrl(author.getProfileImageUrl());
        comment.setContent(req.content().trim());
        comment.setCreatedAt(Instant.now());
        comment.setUpdatedAt(Instant.now());
        Comment saved = commentRepository.save(comment);

        if (targetPost != null) {
            targetPost.setCommentsCount(targetPost.getCommentsCount() + 1);
            postRepository.save(targetPost);
            notificationService.notify(
                    author, targetPost.getAuthorId(), "COMMENT", "POST", targetPost.getId(),
                    author.getName() + " commented on your post"
            );
        }

        return toResponse(saved, userId);
    }

    public CommentResponse update(String commentId, String userId, UpdateCommentRequest req) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        if (!userId.equals(comment.getAuthorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own comments");
        }
        comment.setContent(req.content().trim());
        comment.setUpdatedAt(Instant.now());
        return toResponse(commentRepository.save(comment), userId);
    }

    public void delete(String commentId, String userId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        if (!userId.equals(comment.getAuthorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own comments");
        }
        commentRepository.delete(comment);
        if ("POST".equals(comment.getTargetType())) {
            postRepository.findById(comment.getTargetId()).ifPresent(post -> {
                post.setCommentsCount(Math.max(0, post.getCommentsCount() - 1));
                postRepository.save(post);
            });
        }
    }

    private String normalizeType(String targetType) {
        if (targetType == null) throw new ApiException(HttpStatus.BAD_REQUEST, "targetType is required");
        String upper = targetType.trim().toUpperCase();
        if (!upper.equals("POST") && !upper.equals("NEWS")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "targetType must be POST or NEWS");
        }
        return upper;
    }

    private CommentResponse toResponse(Comment c, String viewerId) {
        return new CommentResponse(
                c.getId(),
                c.getTargetType(),
                c.getTargetId(),
                c.getAuthorId(),
                c.getAuthorUsername(),
                c.getAuthorName(),
                c.getAuthorAvatarUrl(),
                c.getContent(),
                viewerId != null && viewerId.equals(c.getAuthorId()),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}

