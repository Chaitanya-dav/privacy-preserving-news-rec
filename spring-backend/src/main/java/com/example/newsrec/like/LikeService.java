package com.example.newsrec.like;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.notification.NotificationService;
import com.example.newsrec.post.Post;
import com.example.newsrec.post.PostRepository;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class LikeService {

    private final LikeRepository likeRepository;
    private final PostRepository postRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    public LikeService(
            LikeRepository likeRepository,
            PostRepository postRepository,
            UserService userService,
            NotificationService notificationService
    ) {
        this.likeRepository = likeRepository;
        this.postRepository = postRepository;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    public Map<String, Object> like(String userId, String targetType, String targetId) {
        String type = normalizeType(targetType);
        String cleanId = targetId.trim();

        if (!likeRepository.existsByUserIdAndTargetTypeAndTargetId(userId, type, cleanId)) {
            try {
                likeRepository.save(new Like(userId, type, cleanId));
                if ("POST".equals(type)) {
                    Post post = postRepository.findById(cleanId)
                            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
                    post.setLikesCount(post.getLikesCount() + 1);
                    postRepository.save(post);
                    User actor = userService.findByIdOrThrow(userId);
                    notificationService.notify(
                            actor, post.getAuthorId(), "LIKE", "POST", post.getId(),
                            actor.getName() + " liked your post"
                    );
                }
            } catch (DuplicateKeyException ignored) {
                // Idempotent duplicate protection
            }
        }

        long count = "POST".equals(type)
                ? postRepository.findById(cleanId).map(Post::getLikesCount).orElse(0L)
                : likeRepository.countByTargetTypeAndTargetId(type, cleanId);
        return Map.of("targetType", type, "targetId", cleanId, "liked", true, "likesCount", count);
    }

    public Map<String, Object> unlike(String userId, String targetType, String targetId) {
        String type = normalizeType(targetType);
        String cleanId = targetId.trim();

        likeRepository.findByUserIdAndTargetTypeAndTargetId(userId, type, cleanId).ifPresent(existing -> {
            likeRepository.delete(existing);
            if ("POST".equals(type)) {
                postRepository.findById(cleanId).ifPresent(post -> {
                    post.setLikesCount(Math.max(0, post.getLikesCount() - 1));
                    postRepository.save(post);
                });
            }
        });

        long count = "POST".equals(type)
                ? postRepository.findById(cleanId).map(Post::getLikesCount).orElse(0L)
                : likeRepository.countByTargetTypeAndTargetId(type, cleanId);
        return Map.of("targetType", type, "targetId", cleanId, "liked", false, "likesCount", count);
    }

    private String normalizeType(String targetType) {
        if (targetType == null) throw new ApiException(HttpStatus.BAD_REQUEST, "targetType is required");
        String upper = targetType.trim().toUpperCase();
        if (!upper.equals("POST") && !upper.equals("NEWS")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "targetType must be POST or NEWS");
        }
        return upper;
    }
}

