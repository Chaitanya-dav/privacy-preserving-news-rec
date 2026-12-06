package com.example.newsrec.feed;

import com.example.newsrec.news.NewsDtos.CategoryCountDto;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.post.PostDtos.PostResponse;

import java.util.List;

public final class FeedDtos {
    private FeedDtos() {}

    public record FeedItemDto(
            String id,
            String itemType, // NEWS or POST
            NewsArticleDto news,
            PostResponse post
    ) {}

    public record FeedResponse(
            String tab,
            String recommendationMode,
            String recommendationNotice,
            List<FeedItemDto> items,
            int page,
            int size,
            long totalItems,
            int totalPages,
            boolean hasMore
    ) {}

    public record TrendingResponse(
            List<CategoryCountDto> categories,
            List<NewsArticleDto> topStories
    ) {}
}

