package com.example.newsrec.bookmark;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.common.PageResponse;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.news.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;
    private final NewsService newsService;

    public BookmarkService(BookmarkRepository bookmarkRepository, NewsService newsService) {
        this.bookmarkRepository = bookmarkRepository;
        this.newsService = newsService;
    }

    public PageResponse<Bookmark> listBookmarks(String userId, int page, int size) {
        int safePage = Math.max(1, page);
        int safeSize = Math.min(50, Math.max(1, size));
        Page<Bookmark> result = bookmarkRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage - 1, safeSize)
        );
        return PageResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    public Bookmark addBookmark(String userId, String newsId) {
        Optional<Bookmark> existing = bookmarkRepository.findByUserIdAndNewsId(userId, newsId);
        if (existing.isPresent()) {
            return existing.get();
        }
        NewsArticleDto article = newsService.getArticleById(newsId);
        Bookmark bookmark = new Bookmark();
        bookmark.setUserId(userId);
        bookmark.setNewsId(article.newsId());
        bookmark.setTitle(article.title());
        bookmark.setCategory(article.category());
        bookmark.setSummary(article.summary());
        bookmark.setImageUrl(article.imageUrl());
        bookmark.setUrl(article.url());
        bookmark.setSource(article.source());
        bookmark.setCreatedAt(Instant.now());
        return bookmarkRepository.save(bookmark);
    }

    public void removeBookmark(String userId, String newsId) {
        Bookmark bookmark = bookmarkRepository.findByUserIdAndNewsId(userId, newsId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Bookmark not found"));
        if (!userId.equals(bookmark.getUserId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not allowed to remove this bookmark");
        }
        bookmarkRepository.delete(bookmark);
    }
}

