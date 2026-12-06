package com.example.newsrec.recommendation;

import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class RecommendationDtos {
    private RecommendationDtos() {}

    public record FlaskRecommendRequest(
            List<String> history,
            @JsonProperty("preferred_categories") List<String> preferredCategories,
            @JsonProperty("top_k") int topK
    ) {}

    public record FlaskRecItem(
            int rank,
            @JsonProperty("news_id") String newsId,
            String title,
            String category,
            String subcategory,
            @JsonProperty("abstract") String articleAbstract,
            String url,
            @JsonProperty("image_url") String imageUrl,
            String source,
            double score,
            @JsonProperty("recommendation_mode") String recommendationMode,
            String checkpoint
    ) {}

    public record FlaskRecommendResponse(
            String mode,
            String notice,
            List<FlaskRecItem> recommendations
    ) {}

    public record RecordInteractionRequest(
            @NotBlank String newsId,
            String interactionType
    ) {}

    public record RecommendationFeedResponse(
            String mode,
            String notice,
            boolean personalized,
            int historySignalsUsed,
            List<NewsArticleDto> recommendations
    ) {}
}

