package com.example.newsrec.post;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.common.PageResponse;
import com.example.newsrec.follow.FollowRepository;
import com.example.newsrec.like.Like;
import com.example.newsrec.like.LikeRepository;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.news.NewsService;
import com.example.newsrec.post.PostDtos.*;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserRepository;
import com.example.newsrec.user.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PostService {

    private final PostRepository postRepository;
    private final UserService userService;
    private final UserRepository userRepository;
    private final NewsService newsService;
    private final LikeRepository likeRepository;
    private final FollowRepository followRepository;

    public PostService(
            PostRepository postRepository,
            UserService userService,
            UserRepository userRepository,
            NewsService newsService,
            LikeRepository likeRepository,
            FollowRepository followRepository
    ) {
        this.postRepository = postRepository;
        this.userService = userService;
        this.userRepository = userRepository;
        this.newsService = newsService;
        this.likeRepository = likeRepository;
        this.followRepository = followRepository;
    }

    public PostResponse createPost(String userId, CreatePostRequest req) {
        User author = userService.findByIdOrThrow(userId);

        Post post = new Post();
        post.setAuthorId(author.getId());
        post.setAuthorUsername(author.getUsername());
        post.setAuthorName(author.getName());
        post.setAuthorAvatarUrl(author.getProfileImageUrl());
        post.setCaption(req.caption().trim());
        post.setImageUrl(req.imageUrl() != null ? req.imageUrl().trim() : "");
        post.setVisibility(normalizeVisibility(req.visibility()));

        if (req.referencedNewsId() != null && !req.referencedNewsId().isBlank()) {
            NewsArticleDto article = newsService.getArticleById(req.referencedNewsId().trim());
            post.setReferencedNewsId(article.newsId());
            post.setReferencedNewsTitle(article.title());
            post.setReferencedNewsCategory(article.category());
            post.setReferencedNewsImageUrl(article.imageUrl());
        }

        post.setCreatedAt(Instant.now());
        post.setUpdatedAt(Instant.now());
        Post saved = postRepository.save(post);

        author.setPostsCount(author.getPostsCount() + 1);
        userRepository.save(author);
        return toResponse(saved, userId, false);
    }

    public PostResponse getPost(String postId, String viewerId) {
        Post post = findByIdOrThrow(postId);
        ensureCanView(post, viewerId);
        boolean liked = viewerId != null && likeRepository.existsByUserIdAndTargetTypeAndTargetId(viewerId, "POST", postId);
        return toResponse(post, viewerId, liked);
    }

    public PostResponse updatePost(String postId, String userId, UpdatePostRequest req) {
        Post post = findByIdOrThrow(postId);
        if (!userId.equals(post.getAuthorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only edit your own posts");
        }
        post.setCaption(req.caption().trim());
        if (req.imageUrl() != null) {
            post.setImageUrl(req.imageUrl().trim());
        }
        if (req.visibility() != null && !req.visibility().isBlank()) {
            post.setVisibility(normalizeVisibility(req.visibility()));
        }
        post.setUpdatedAt(Instant.now());
        Post saved = postRepository.save(post);
        boolean liked = likeRepository.existsByUserIdAndTargetTypeAndTargetId(userId, "POST", postId);
        return toResponse(saved, userId, liked);
    }

    public void deletePost(String postId, String userId) {
        Post post = findByIdOrThrow(postId);
        if (!userId.equals(post.getAuthorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only delete your own posts");
        }
        postRepository.delete(post);
    }

    public PageResponse<PostResponse> listUserPosts(String username, String viewerId, int page, int size) {
        User target = userService.findByUsernameOrThrow(username);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));

        boolean isOwner = viewerId != null && viewerId.equals(target.getId());
        boolean isFollower = viewerId != null && followRepository.existsByFollowerIdAndFollowingId(viewerId, target.getId());
        boolean isPrivate = target.getPrivacySettings() != null
                && "PRIVATE".equalsIgnoreCase(target.getPrivacySettings().getProfileVisibility());

        if (isPrivate && !isOwner && !isFollower) {
            return PageResponse.of(List.of(), safePage, safeSize, 0);
        }

        Page<Post> result = (isOwner || isFollower)
                ? postRepository.findByAuthorIdOrderByCreatedAtDesc(target.getId(), PageRequest.of(safePage - 1, safeSize))
                : postRepository.findByAuthorIdAndVisibilityOrderByCreatedAtDesc(target.getId(), "PUBLIC", PageRequest.of(safePage - 1, safeSize));

        List<PostResponse> responses = mapWithLikedState(result.getContent(), viewerId);
        return PageResponse.of(responses, safePage, safeSize, result.getTotalElements());
    }

    public List<PostResponse> mapWithLikedState(List<Post> posts, String viewerId) {
        if (posts.isEmpty()) return List.of();
        Set<String> likedIds = viewerId == null ? Set.of() :
                likeRepository.findByUserIdAndTargetTypeAndTargetIdIn(
                        viewerId, "POST", posts.stream().map(Post::getId).toList()
                ).stream().map(Like::getTargetId).collect(Collectors.toSet());
        return posts.stream()
                .map(p -> toResponse(p, viewerId, likedIds.contains(p.getId())))
                .toList();
    }

    public Post findByIdOrThrow(String postId) {
        return postRepository.findById(postId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private void ensureCanView(Post post, String viewerId) {
        if (!"FOLLOWERS".equalsIgnoreCase(post.getVisibility())) {
            return;
        }
        if (viewerId != null && (viewerId.equals(post.getAuthorId())
                || followRepository.existsByFollowerIdAndFollowingId(viewerId, post.getAuthorId()))) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "This post is visible to followers only");
    }

    private String normalizeVisibility(String visibility) {
        if (visibility != null && "FOLLOWERS".equalsIgnoreCase(visibility.trim())) {
            return "FOLLOWERS";
        }
        return "PUBLIC";
    }

    private PostResponse toResponse(Post p, String viewerId, boolean likedByMe) {
        ReferencedNewsSummary ref = (p.getReferencedNewsId() != null && !p.getReferencedNewsId().isBlank())
                ? new ReferencedNewsSummary(p.getReferencedNewsId(), p.getReferencedNewsTitle(), p.getReferencedNewsCategory(), p.getReferencedNewsImageUrl())
                : null;
        return new PostResponse(
                p.getId(),
                p.getAuthorId(),
                p.getAuthorUsername(),
                p.getAuthorName(),
                p.getAuthorAvatarUrl(),
                p.getCaption(),
                p.getImageUrl(),
                ref,
                p.getVisibility(),
                p.getLikesCount(),
                p.getCommentsCount(),
                likedByMe,
                viewerId != null && viewerId.equals(p.getAuthorId()),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
