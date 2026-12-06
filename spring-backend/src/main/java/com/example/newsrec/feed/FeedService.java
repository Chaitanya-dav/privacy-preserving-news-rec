package com.example.newsrec.feed;

import com.example.newsrec.bookmark.Bookmark;
import com.example.newsrec.bookmark.BookmarkRepository;
import com.example.newsrec.comment.CommentRepository;
import com.example.newsrec.feed.FeedDtos.*;
import com.example.newsrec.follow.Follow;
import com.example.newsrec.follow.FollowRepository;
import com.example.newsrec.like.Like;
import com.example.newsrec.like.LikeRepository;
import com.example.newsrec.news.NewsDtos.CategoryCountDto;
import com.example.newsrec.news.NewsDtos.FlaskNewsArticle;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.news.NewsService;
import com.example.newsrec.post.Post;
import com.example.newsrec.post.PostDtos.PostResponse;
import com.example.newsrec.post.PostRepository;
import com.example.newsrec.post.PostService;
import com.example.newsrec.recommendation.RecommendationDtos.RecommendationFeedResponse;
import com.example.newsrec.recommendation.RecommendationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class FeedService {

    private final PostRepository postRepository;
    private final PostService postService;
    private final FollowRepository followRepository;
    private final NewsService newsService;
    private final RecommendationService recommendationService;
    private final LikeRepository likeRepository;
    private final BookmarkRepository bookmarkRepository;
    private final CommentRepository commentRepository;

    public FeedService(
            PostRepository postRepository,
            PostService postService,
            FollowRepository followRepository,
            NewsService newsService,
            RecommendationService recommendationService,
            LikeRepository likeRepository,
            BookmarkRepository bookmarkRepository,
            CommentRepository commentRepository
    ) {
        this.postRepository = postRepository;
        this.postService = postService;
        this.followRepository = followRepository;
        this.newsService = newsService;
        this.recommendationService = recommendationService;
        this.likeRepository = likeRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.commentRepository = commentRepository;
    }

    public FeedResponse getFeed(String userId, String tab, String category, String query, int page, int size) {
        String normalizedTab = tab == null ? "for-you" : tab.trim().toLowerCase(Locale.ROOT);
        int safePage = Math.max(1, page);
        int safeSize = Math.min(40, Math.max(1, size));

        return switch (normalizedTab) {
            case "following" -> buildFollowingFeed(userId, safePage, safeSize);
            case "latest" -> buildLatestFeed(userId, category, query, safePage, safeSize);
            default -> buildForYouFeed(userId, category, safePage, safeSize);
        };
    }

    private FeedResponse buildForYouFeed(String userId, String category, int page, int size) {
        RecommendationFeedResponse recResp = recommendationService.getRecommendationsForUser(userId, 20);
        List<NewsArticleDto> recs = recResp.recommendations();

        if (category != null && !category.isBlank()) {
            String catNorm = category.trim().toLowerCase(Locale.ROOT);
            recs = recs.stream()
                    .filter(a -> a.category() != null && a.category().toLowerCase(Locale.ROOT).equals(catNorm))
                    .toList();
            if (recs.isEmpty()) {
                recs = enrichNews(userId, newsService.listNews(catNorm, "", 1, 15).articles());
            }
        }

        Page<Post> recentPosts = postRepository.findByVisibilityOrderByCreatedAtDesc(
                "PUBLIC", PageRequest.of(page - 1, Math.max(4, size / 2))
        );
        List<PostResponse> postDtos = postService.mapWithLikedState(recentPosts.getContent(), userId);

        List<FeedItemDto> combined = new ArrayList<>();
        if (page == 1) {
            int pIdx = 0;
            for (int i = 0; i < recs.size(); i++) {
                NewsArticleDto n = recs.get(i);
                combined.add(new FeedItemDto("news-" + n.newsId(), "NEWS", n, null));
                if ((i + 1) % 2 == 0 && pIdx < postDtos.size()) {
                    PostResponse p = postDtos.get(pIdx++);
                    combined.add(new FeedItemDto("post-" + p.id(), "POST", null, p));
                }
            }
            while (pIdx < postDtos.size()) {
                PostResponse p = postDtos.get(pIdx++);
                combined.add(new FeedItemDto("post-" + p.id(), "POST", null, p));
            }
        } else {
            for (PostResponse p : postDtos) {
                combined.add(new FeedItemDto("post-" + p.id(), "POST", null, p));
            }
            List<NewsArticleDto> moreNews = enrichNews(userId, newsService.listNews(category, "", page, size).articles());
            for (NewsArticleDto n : moreNews) {
                combined.add(new FeedItemDto("news-" + n.newsId(), "NEWS", n, null));
            }
        }

        boolean hasMore = recentPosts.hasNext() || (page * size < newsService.getCatalogueArticles().size());
        return new FeedResponse(
                "for-you",
                recResp.mode(),
                recResp.notice(),
                combined,
                page,
                size,
                combined.size(),
                hasMore ? page + 1 : page,
                hasMore
        );
    }

    private FeedResponse buildFollowingFeed(String userId, int page, int size) {
        List<String> followedIds = followRepository.findByFollowerId(userId).stream()
                .map(Follow::getFollowingId)
                .collect(Collectors.toCollection(ArrayList::new));
        followedIds.add(userId);

        Page<Post> posts = postRepository.findByAuthorIdInOrderByCreatedAtDesc(
                followedIds, PageRequest.of(page - 1, size)
        );
        List<FeedItemDto> items = postService.mapWithLikedState(posts.getContent(), userId).stream()
                .map(p -> new FeedItemDto("post-" + p.id(), "POST", null, p))
                .toList();

        return new FeedResponse(
                "following",
                "social_following",
                null,
                items,
                page,
                size,
                posts.getTotalElements(),
                posts.getTotalPages(),
                posts.hasNext()
        );
    }

    private FeedResponse buildLatestFeed(String userId, String category, String query, int page, int size) {
        Page<Post> posts = postRepository.findByVisibilityOrderByCreatedAtDesc(
                "PUBLIC", PageRequest.of(page - 1, Math.max(3, size / 3))
        );
        List<PostResponse> postDtos = postService.mapWithLikedState(posts.getContent(), userId);

        var newsPage = newsService.listNews(category, query, page, size);
        List<NewsArticleDto> newsDtos = enrichNews(userId, newsPage.articles());

        List<FeedItemDto> items = new ArrayList<>();
        if (query == null || query.isBlank()) {
            if (category == null || category.isBlank()) {
                for (PostResponse p : postDtos) {
                    items.add(new FeedItemDto("post-" + p.id(), "POST", null, p));
                }
            }
        }
        for (NewsArticleDto n : newsDtos) {
            items.add(new FeedItemDto("news-" + n.newsId(), "NEWS", n, null));
        }

        int totalPages = Math.max(1, (int) Math.ceil((double) newsPage.total() / size));
        return new FeedResponse(
                "latest",
                "catalogue_latest",
                null,
                items,
                page,
                size,
                newsPage.total(),
                totalPages,
                page < totalPages || posts.hasNext()
        );
    }

    public TrendingResponse getTrending(String userId) {
        List<CategoryCountDto> categories = newsService.getCategories().stream()
                .sorted(Comparator.comparingInt(CategoryCountDto::count).reversed())
                .limit(8)
                .toList();

        List<FlaskNewsArticle> all = newsService.getCatalogueArticles();
        List<NewsArticleDto> topStories = all.stream()
                .limit(5)
                .map(a -> enrichSingleNews(userId, a))
                .toList();

        return new TrendingResponse(categories, topStories);
    }

    public List<NewsArticleDto> enrichNews(String userId, List<NewsArticleDto> base) {
        if (base.isEmpty()) return base;
        List<String> ids = base.stream().map(NewsArticleDto::newsId).toList();
        Set<String> likedIds = userId == null ? Set.of() :
                likeRepository.findByUserIdAndTargetTypeAndTargetIdIn(userId, "NEWS", ids)
                        .stream().map(Like::getTargetId).collect(Collectors.toSet());
        Set<String> bookmarkedIds = userId == null ? Set.of() :
                bookmarkRepository.findByUserId(userId)
                        .stream().map(Bookmark::getNewsId).collect(Collectors.toSet());

        return base.stream()
                .map(a -> new NewsArticleDto(
                        a.newsId(),
                        a.title(),
                        a.category(),
                        a.subcategory(),
                        a.summary(),
                        a.imageUrl(),
                        a.url(),
                        a.source(),
                        likeRepository.countByTargetTypeAndTargetId("NEWS", a.newsId()),
                        commentRepository.countByTargetTypeAndTargetId("NEWS", a.newsId()),
                        likedIds.contains(a.newsId()),
                        bookmarkedIds.contains(a.newsId()),
                        a.recommendationScore(),
                        a.recommendationMode()
                ))
                .toList();
    }

    private NewsArticleDto enrichSingleNews(String userId, FlaskNewsArticle a) {
        boolean liked = userId != null && likeRepository.existsByUserIdAndTargetTypeAndTargetId(userId, "NEWS", a.newsId());
        boolean bookmarked = userId != null && bookmarkRepository.existsByUserIdAndNewsId(userId, a.newsId());
        long likes = likeRepository.countByTargetTypeAndTargetId("NEWS", a.newsId());
        long comments = commentRepository.countByTargetTypeAndTargetId("NEWS", a.newsId());
        return newsService.toDto(a, likes, comments, liked, bookmarked, null, null);
    }
}

