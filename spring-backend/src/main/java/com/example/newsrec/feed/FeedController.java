package com.example.newsrec.feed;

import com.example.newsrec.feed.FeedDtos.FeedResponse;
import com.example.newsrec.feed.FeedDtos.TrendingResponse;
import com.example.newsrec.security.AuthUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/feed")
public class FeedController {

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping
    public ResponseEntity<FeedResponse> getFeed(
            @RequestParam(defaultValue = "for-you") String tab,
            @RequestParam(defaultValue = "") String category,
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "16") int size
    ) {
        return ResponseEntity.ok(
                feedService.getFeed(AuthUtils.requireCurrentUser().getId(), tab, category, q, page, size)
        );
    }

    @GetMapping("/trending")
    public ResponseEntity<TrendingResponse> getTrending() {
        return ResponseEntity.ok(feedService.getTrending(AuthUtils.requireCurrentUser().getId()));
    }
}

