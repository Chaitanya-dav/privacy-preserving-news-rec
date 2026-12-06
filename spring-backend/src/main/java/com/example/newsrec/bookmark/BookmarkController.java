package com.example.newsrec.bookmark;

import com.example.newsrec.common.PageResponse;
import com.example.newsrec.security.AuthUtils;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/bookmarks")
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    public record BookmarkRequest(@NotBlank String newsId) {}

    @GetMapping
    public ResponseEntity<PageResponse<Bookmark>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(bookmarkService.listBookmarks(AuthUtils.requireCurrentUser().getId(), page, size));
    }

    @PostMapping
    public ResponseEntity<Bookmark> add(@jakarta.validation.Valid @RequestBody BookmarkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookmarkService.addBookmark(AuthUtils.requireCurrentUser().getId(), request.newsId().trim()));
    }

    @DeleteMapping("/{newsId}")
    public ResponseEntity<Map<String, String>> remove(@PathVariable String newsId) {
        bookmarkService.removeBookmark(AuthUtils.requireCurrentUser().getId(), newsId);
        return ResponseEntity.ok(Map.of("message", "Bookmark removed"));
    }
}

