package com.example.newsrec.news;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.news.NewsDtos.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.*;

@Service
public class NewsService {

    private static final Logger log = LoggerFactory.getLogger(NewsService.class);

    private final RestClient mlRestClient;

    private volatile List<FlaskNewsArticle> cachedCatalogue = List.of();
    private volatile String cachedSource = "unavailable";
    private volatile Instant cacheLoadedAt = Instant.EPOCH;

    public NewsService(RestClient mlRestClient) {
        this.mlRestClient = mlRestClient;
    }

    public synchronized void invalidateCache() {
        cacheLoadedAt = Instant.EPOCH;
    }

    public List<FlaskNewsArticle> getCatalogueArticles() {
        if (!cachedCatalogue.isEmpty() && Instant.now().minusSeconds(60).isBefore(cacheLoadedAt)) {
            return cachedCatalogue;
        }
        try {
            FlaskNewsListResponse resp = mlRestClient.get()
                    .uri("/api/news/?page=1&per_page=100")
                    .retrieve()
                    .body(FlaskNewsListResponse.class);
            if (resp != null && resp.articles() != null) {
                cachedCatalogue = resp.articles();
                cachedSource = resp.source() != null ? resp.source() : "mind";
                cacheLoadedAt = Instant.now();
                return cachedCatalogue;
            }
        } catch (Exception ex) {
            log.warn("Failed to fetch news catalogue from ML service: {}", ex.getMessage());
        }
        return cachedCatalogue;
    }

    public String getCatalogueSource() {
        getCatalogueArticles();
        return cachedSource;
    }

    public NewsListPageResponse listNews(String category, String query, int page, int perPage) {
        int safePage = Math.max(1, page);
        int safePerPage = Math.min(100, Math.max(1, perPage));
        List<FlaskNewsArticle> all = getCatalogueArticles();
        boolean available = !all.isEmpty();

        String catNorm = category == null ? "" : category.trim().toLowerCase(Locale.ROOT);
        String qNorm = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);

        List<FlaskNewsArticle> filtered = all.stream()
                .filter(a -> catNorm.isEmpty() || (a.category() != null && a.category().toLowerCase(Locale.ROOT).equals(catNorm)))
                .filter(a -> qNorm.isEmpty()
                        || (a.title() != null && a.title().toLowerCase(Locale.ROOT).contains(qNorm))
                        || a.resolvedAbstract().toLowerCase(Locale.ROOT).contains(qNorm)
                        || (a.category() != null && a.category().toLowerCase(Locale.ROOT).contains(qNorm)))
                .toList();

        int start = Math.min((safePage - 1) * safePerPage, filtered.size());
        int end = Math.min(start + safePerPage, filtered.size());
        List<NewsArticleDto> items = filtered.subList(start, end).stream()
                .map(a -> toDto(a, 0, 0, false, false, null, null))
                .toList();

        return new NewsListPageResponse(
                cachedSource,
                available,
                filtered.size(),
                safePage,
                safePerPage,
                items
        );
    }

    public NewsArticleDto getArticleById(String newsId) {
        Optional<FlaskNewsArticle> fromCache = getCatalogueArticles().stream()
                .filter(a -> newsId.equals(a.newsId()))
                .findFirst();
        if (fromCache.isPresent()) {
            return toDto(fromCache.get(), 0, 0, false, false, null, null);
        }
        try {
            FlaskNewsArticle article = mlRestClient.get()
                    .uri("/api/news/{id}", newsId)
                    .retrieve()
                    .body(FlaskNewsArticle.class);
            if (article != null && article.newsId() != null) {
                return toDto(article, 0, 0, false, false, null, null);
            }
        } catch (Exception ex) {
            log.debug("ML service lookup failed for article {}: {}", newsId, ex.getMessage());
        }
        throw new ApiException(HttpStatus.NOT_FOUND, "News article not found");
    }

    public Optional<FlaskNewsArticle> findRawArticle(String newsId) {
        return getCatalogueArticles().stream()
                .filter(a -> newsId.equals(a.newsId()))
                .findFirst();
    }

    public List<CategoryCountDto> getCategories() {
        List<FlaskNewsArticle> all = getCatalogueArticles();
        if (all.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> counts = new TreeMap<>();
        for (FlaskNewsArticle a : all) {
            String cat = (a.category() == null || a.category().isBlank()) ? "other" : a.category().toLowerCase(Locale.ROOT);
            counts.merge(cat, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new CategoryCountDto(e.getKey(), e.getValue()))
                .toList();
    }

    public byte[] fetchArticleImage(String filename) {
        if (!filename.matches("^[A-Za-z0-9_-]+\\.(jpg|jpeg|png|webp)$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid image filename");
        }
        try {
            byte[] bytes = mlRestClient.get()
                    .uri("/api/news/images/{filename}", filename)
                    .retrieve()
                    .body(byte[].class);
            if (bytes == null || bytes.length == 0) {
                throw new ApiException(HttpStatus.NOT_FOUND, "Image not found");
            }
            return bytes;
        } catch (ApiException ae) {
            throw ae;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Image not available");
        }
    }

    public MlHealthResponse getMlHealth() {
        try {
            MlHealthResponse resp = mlRestClient.get()
                    .uri("/api/health")
                    .retrieve()
                    .body(MlHealthResponse.class);
            if (resp != null) {
                return resp;
            }
        } catch (Exception ex) {
            log.debug("ML service health check failed: {}", ex.getMessage());
        }
        return new MlHealthResponse("unavailable", "news-rec-api", false, false, null, 0);
    }

    @SuppressWarnings("unchecked")
    public TrainingMetricsSummary getMetricsSummary() {
        try {
            Map<String, Object> body = mlRestClient.get()
                    .uri("/api/metrics/summary")
                    .retrieve()
                    .body(Map.class);
            if (body != null) {
                Map<String, Object> cen = body.get("centralized") instanceof Map ? (Map<String, Object>) body.get("centralized") : Map.of();
                Map<String, Object> fed = body.get("federated") instanceof Map ? (Map<String, Object>) body.get("federated") : Map.of();
                return new TrainingMetricsSummary(cen, fed, !cen.isEmpty() || !fed.isEmpty());
            }
        } catch (Exception ex) {
            log.debug("Could not fetch metrics summary from ML service: {}", ex.getMessage());
        }
        return new TrainingMetricsSummary(Map.of(), Map.of(), false);
    }

    public NewsArticleDto toDto(
            FlaskNewsArticle a,
            long likesCount,
            long commentsCount,
            boolean likedByMe,
            boolean bookmarkedByMe,
            Double recScore,
            String recMode
    ) {
        return new NewsArticleDto(
                a.newsId(),
                a.title() != null ? a.title() : a.newsId(),
                a.category() != null ? a.category() : "news",
                a.subcategory() != null ? a.subcategory() : "",
                a.resolvedAbstract(),
                a.imageUrl() != null ? a.imageUrl() : "",
                a.url() != null ? a.url() : "",
                a.source() != null && !a.source().isBlank() ? a.source() : "MIND dataset",
                likesCount,
                commentsCount,
                likedByMe,
                bookmarkedByMe,
                recScore,
                recMode
        );
    }
}

