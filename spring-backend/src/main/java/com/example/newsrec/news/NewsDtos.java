package com.example.newsrec.news;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public final class NewsDtos {
    private NewsDtos() {}

    public record FlaskNewsArticle(
            @JsonProperty("news_id") String newsId,
            String title,
            String category,
            String subcategory,
            String abstractText,
            @JsonProperty("abstract") String articleAbstract,
            @JsonProperty("image_url") String imageUrl,
            String url,
            String source
    ) {
        public String resolvedAbstract() {
            return articleAbstract != null ? articleAbstract : (abstractText != null ? abstractText : "");
        }
    }

    public record FlaskNewsListResponse(
            String source,
            int total,
            int page,
            @JsonProperty("per_page") int perPage,
            List<FlaskNewsArticle> articles
    ) {}

    public record CategoryCountDto(
            String category,
            int count
    ) {}

    public record FlaskCategoriesResponse(
            String source,
            List<CategoryCountDto> categories
    ) {}

    public record NewsArticleDto(
            String newsId,
            String title,
            String category,
            String subcategory,
            String summary,
            String imageUrl,
            String url,
            String source,
            long likesCount,
            long commentsCount,
            boolean likedByMe,
            boolean bookmarkedByMe,
            Double recommendationScore,
            String recommendationMode
    ) {}

    public record NewsListPageResponse(
            String source,
            boolean mlServiceAvailable,
            int total,
            int page,
            int perPage,
            List<NewsArticleDto> articles
    ) {}

    public record MlHealthResponse(
            String status,
            String service,
            @JsonProperty("model_loaded") Boolean modelLoaded,
            @JsonProperty("cache_loaded") Boolean cacheLoaded,
            String checkpoint,
            @JsonProperty("articles_count") Integer articlesCount
    ) {}

    public record TrainingMetricsSummary(
            Map<String, Object> centralized,
            Map<String, Object> federated,
            boolean available
    ) {}
}

