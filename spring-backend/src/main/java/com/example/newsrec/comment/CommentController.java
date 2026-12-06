package com.example.newsrec.comment;

import com.example.newsrec.comment.CommentDtos.*;
import com.example.newsrec.common.PageResponse;
import com.example.newsrec.security.AuthUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<CommentResponse>> list(
            @RequestParam String targetType,
            @RequestParam String targetId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(commentService.list(
                targetType, targetId, AuthUtils.requireCurrentUser().getId(), page, size
        ));
    }

    @PostMapping
    public ResponseEntity<CommentResponse> create(@Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(commentService.create(AuthUtils.requireCurrentUser().getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CommentResponse> update(
            @PathVariable String id,
            @Valid @RequestBody UpdateCommentRequest request
    ) {
        return ResponseEntity.ok(commentService.update(id, AuthUtils.requireCurrentUser().getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable String id) {
        commentService.delete(id, AuthUtils.requireCurrentUser().getId());
        return ResponseEntity.ok(Map.of("message", "Comment deleted"));
    }
}

