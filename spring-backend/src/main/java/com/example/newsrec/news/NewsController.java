package com.example.newsrec.news;

import com.example.newsrec.bookmark.BookmarkRepository;
import com.example.newsrec.comment.CommentRepository;
import com.example.newsrec.like.LikeRepository;
import com.example.newsrec.news.NewsDtos.*;
import com.example.newsrec.security.AuthUtils;
import com.example.newsrec.security.UserPrincipal;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService newsService;
    private final LikeRepository likeRepository;
    private final BookmarkRepository bookmarkRepository;
    private final CommentRepository commentRepository;

    public NewsController(
            NewsService newsService,
            LikeRepository likeRepository,
            BookmarkRepository bookmarkRepository,
            CommentRepository commentRepository
    ) {
        this.newsService = newsService;
        this.likeRepository = likeRepository;
        this.bookmarkRepository = bookmarkRepository;
        this.commentRepository = commentRepository;
    }

    @GetMapping
    public ResponseEntity<NewsListPageResponse> listNews(
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(name = "per_page", defaultValue = "20") int perPage
    ) {
        return ResponseEntity.ok(newsService.listNews(category, q, page, perPage));
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryCountDto>> getCategories() {
        return ResponseEntity.ok(newsService.getCategories());
    }

    @GetMapping("/metrics/summary")
    public ResponseEntity<TrainingMetricsSummary> getMetricsSummary() {
        return ResponseEntity.ok(newsService.getMetricsSummary());
    }

    @GetMapping("/images/{filename}")
    public ResponseEntity<byte[]> getArticleImage(@PathVariable String filename) {
        byte[] bytes = newsService.fetchArticleImage(filename);
        MediaType type = filename.toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS))
                .contentType(type)
                .body(bytes);
    }

    @GetMapping("/{newsId}")
    public ResponseEntity<NewsArticleDto> getArticle(@PathVariable String newsId) {
        NewsArticleDto base = newsService.getArticleById(newsId);
        UserPrincipal current = AuthUtils.optionalCurrentUser();
        String uid = current != null ? current.getId() : null;
        long likes = likeRepository.countByTargetTypeAndTargetId("NEWS", base.newsId());
        long comments = commentRepository.countByTargetTypeAndTargetId("NEWS", base.newsId());
        boolean liked = uid != null && likeRepository.existsByUserIdAndTargetTypeAndTargetId(uid, "NEWS", base.newsId());
        boolean bookmarked = uid != null && bookmarkRepository.existsByUserIdAndNewsId(uid, base.newsId());
        return ResponseEntity.ok(new NewsArticleDto(
                base.newsId(), base.title(), base.category(), base.subcategory(),
                base.summary(), base.imageUrl(), base.url(), base.source(),
                likes, comments, liked, bookmarked, base.recommendationScore(), base.recommendationMode()
        ));
    }
}
