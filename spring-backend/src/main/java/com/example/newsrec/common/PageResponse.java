package com.example.newsrec.common;

import java.util.List;

public record PageResponse<T>(
        List<T> items,
        int page,
        int size,
        long totalItems,
        int totalPages,
        boolean hasMore
) {
    public static <T> PageResponse<T> of(List<T> items, int page, int size, long totalItems) {
        int totalPages = size <= 0 ? 1 : (int) Math.ceil((double) totalItems / size);
        boolean hasMore = page < totalPages;
        return new PageResponse<>(items, page, size, totalItems, totalPages, hasMore);
    }
}

