package com.example.newsrec.recommendation;

import com.example.newsrec.bookmark.Bookmark;
import com.example.newsrec.bookmark.BookmarkRepository;
import com.example.newsrec.like.Like;
import com.example.newsrec.like.LikeRepository;
import com.example.newsrec.news.NewsDtos.FlaskNewsArticle;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.news.NewsService;
import com.example.newsrec.privacy.PrivacyService;
import com.example.newsrec.privacy.ReadingInteraction;
import com.example.newsrec.privacy.ReadingInteractionRepository;
import com.example.newsrec.recommendation.RecommendationDtos.*;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private final RestClient mlRestClient;
    private final UserService userService;
    private final NewsService newsService;
    private final PrivacyService privacyService;
    private final ReadingInteractionRepository interactionRepository;
    private final BookmarkRepository bookmarkRepository;
    private final LikeRepository likeRepository;

    public RecommendationService(
            RestClient mlRestClient,
            UserService userService,
            NewsService newsService,
            PrivacyService privacyService,
            ReadingInteractionRepository interactionRepository,
            BookmarkRepository bookmarkRepository,
            LikeRepository likeRepository
    ) {
        this.mlRestClient = mlRestClient;
        this.userService = userService;
        this.newsService = newsService;
        this.privacyService = privacyService;
        this.interactionRepository = interactionRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.likeRepository = likeRepository;
    }

    public void recordInteraction(String userId, RecordInteractionRequest req) {
        String newsId = req.newsId().trim();
        NewsArticleDto article = newsService.getArticleById(newsId);
        privacyService.recordInteractionIfPermitted(
                userId, article.newsId(), article.category(), req.interactionType()
        );
    }

    public RecommendationFeedResponse getRecommendationsForUser(String userId, int topK) {
        int safeTopK = Math.min(30, Math.max(1, topK));
        User user = userService.findByIdOrThrow(userId);
        User.PrivacySettings ps = user.getPrivacySettings();
        boolean allowPersonalization = ps == null || ps.isAllowPersonalizedRecommendations();

        if (!allowPersonalization) {
            List<NewsArticleDto> general = buildCatalogueFallback(userId, List.of(), Set.of(), safeTopK, "personalization_disabled");
            return new RecommendationFeedResponse(
                    "personalization_disabled",
                    "Personalized recommendations are turned off in your privacy settings. Showing general news.",
                    false,
                    0,
                    general
            );
        }

        // Collect pseudonymous interaction signals (news IDs only — zero PII sent to Flask)
        List<String> historyIds = interactionRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 50))
                .stream()
                .map(ReadingInteraction::getNewsId)
                .distinct()
                .toList();

        List<String> preferredCategories = user.getPreferredCategories() != null
                ? user.getPreferredCategories()
                : List.of();

        try {
            FlaskRecommendRequest payload = new FlaskRecommendRequest(historyIds, preferredCategories, safeTopK);
            FlaskRecommendResponse flaskResp = mlRestClient.post()
                    .uri("/api/recommend/")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(FlaskRecommendResponse.class);

            if (flaskResp != null && flaskResp.recommendations() != null && !flaskResp.recommendations().isEmpty()) {
                List<NewsArticleDto> mapped = mapFlaskRecommendations(userId, flaskResp);
                String mode = flaskResp.mode() != null ? flaskResp.mode() : "model";
                boolean isNeuralModel = "model".equalsIgnoreCase(mode);
                return new RecommendationFeedResponse(
                        mode,
                        flaskResp.notice(),
                        isNeuralModel || !historyIds.isEmpty() || !preferredCategories.isEmpty(),
                        historyIds.size(),
                        mapped
                );
            }
        } catch (Exception ex) {
            log.warn("Flask ML service unavailable during recommendation request: {}", ex.getMessage());
        }

        List<NewsArticleDto> fallback = buildCatalogueFallback(
                userId, preferredCategories, new HashSet<>(historyIds), safeTopK, "spring_fallback"
        );
        return new RecommendationFeedResponse(
                "spring_fallback",
                "ML recommendation service is temporarily unavailable; showing category and catalogue fallback.",
                !preferredCategories.isEmpty(),
                historyIds.size(),
                fallback
        );
    }

    public RecommendationFeedResponse getDemoRecommendations() {
        try {
            FlaskRecommendResponse resp = mlRestClient.get()
                    .uri("/api/recommend/demo")
                    .retrieve()
                    .body(FlaskRecommendResponse.class);
            if (resp != null && resp.recommendations() != null) {
                List<NewsArticleDto> mapped = mapFlaskRecommendations(null, resp);
                return new RecommendationFeedResponse(
                        resp.mode() != null ? resp.mode() : "demo_category_fallback",
                        "Demo recommendations based on sample seed articles.",
                        false,
                        0,
                        mapped
                );
            }
        } catch (Exception ex) {
            log.debug("Demo recommendations unavailable from ML service: {}", ex.getMessage());
        }
        return new RecommendationFeedResponse("unavailable", "ML service unavailable", false, 0, List.of());
    }

    private List<NewsArticleDto> mapFlaskRecommendations(String userId, FlaskRecommendResponse resp) {
        Set<String> bookmarkedIds = getBookmarkedIds(userId);
        Set<String> likedIds = getLikedNewsIds(userId, resp.recommendations().stream().map(FlaskRecItem::newsId).toList());
        String respMode = resp.mode() != null ? resp.mode() : "model";

        List<NewsArticleDto> list = new ArrayList<>();
        for (FlaskRecItem item : resp.recommendations()) {
            Optional<FlaskNewsArticle> catArticle = newsService.findRawArticle(item.newsId());
            String imageUrl = item.imageUrl() != null && !item.imageUrl().isBlank()
                    ? item.imageUrl()
                    : catArticle.map(FlaskNewsArticle::imageUrl).orElse("");
            String summary = item.articleAbstract() != null && !item.articleAbstract().isBlank()
                    ? item.articleAbstract()
                    : catArticle.map(FlaskNewsArticle::resolvedAbstract).orElse("");
            String url = item.url() != null && !item.url().isBlank()
                    ? item.url()
                    : catArticle.map(FlaskNewsArticle::url).orElse("");
            String source = item.source() != null && !item.source().isBlank()
                    ? item.source()
                    : catArticle.map(FlaskNewsArticle::source).orElse("MIND dataset");
            long likes = likeRepository.countByTargetTypeAndTargetId("NEWS", item.newsId());

            list.add(new NewsArticleDto(
                    item.newsId(),
                    item.title() != null ? item.title() : item.newsId(),
                    item.category() != null ? item.category() : "news",
                    item.subcategory() != null ? item.subcategory() : "",
                    summary,
                    imageUrl,
                    url,
                    source,
                    likes,
                    0L,
                    likedIds.contains(item.newsId()),
                    bookmarkedIds.contains(item.newsId()),
                    item.score(),
                    item.recommendationMode() != null ? item.recommendationMode() : respMode
            ));
        }
        return list;
    }

    private List<NewsArticleDto> buildCatalogueFallback(
            String userId,
            List<String> preferredCategories,
            Set<String> seenIds,
            int topK,
            String mode
    ) {
        List<FlaskNewsArticle> catalogue = newsService.getCatalogueArticles();
        Set<String> prefSet = preferredCategories.stream()
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<FlaskNewsArticle> sorted = catalogue.stream()
                .filter(a -> !seenIds.contains(a.newsId()))
                .sorted(Comparator
                        .<FlaskNewsArticle, Integer>comparing(a -> prefSet.contains(
                                a.category() != null ? a.category().toLowerCase(Locale.ROOT) : "") ? 0 : 1)
                        .thenComparing(FlaskNewsArticle::newsId))
                .limit(topK)
                .toList();

        Set<String> bookmarkedIds = getBookmarkedIds(userId);
        Set<String> likedIds = getLikedNewsIds(userId, sorted.stream().map(FlaskNewsArticle::newsId).toList());

        return sorted.stream()
                .map(a -> newsService.toDto(
                        a,
                        likeRepository.countByTargetTypeAndTargetId("NEWS", a.newsId()),
                        0L,
                        likedIds.contains(a.newsId()),
                        bookmarkedIds.contains(a.newsId()),
                        prefSet.contains(a.category() != null ? a.category().toLowerCase(Locale.ROOT) : "") ? 1.0 : 0.0,
                        mode
                ))
                .toList();
    }

    private Set<String> getBookmarkedIds(String userId) {
        if (userId == null) return Set.of();
        return bookmarkRepository.findByUserId(userId).stream()
                .map(Bookmark::getNewsId)
                .collect(Collectors.toSet());
    }

    private Set<String> getLikedNewsIds(String userId, List<String> newsIds) {
        if (userId == null || newsIds.isEmpty()) return Set.of();
        return likeRepository.findByUserIdAndTargetTypeAndTargetIdIn(userId, "NEWS", newsIds)
                .stream()
                .map(Like::getTargetId)
                .collect(Collectors.toSet());
    }
}

