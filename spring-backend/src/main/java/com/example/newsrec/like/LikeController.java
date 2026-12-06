package com.example.newsrec.like;

import com.example.newsrec.security.AuthUtils;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/likes")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    public record LikeRequest(@NotBlank String targetType, @NotBlank String targetId) {}

    @PostMapping
    public ResponseEntity<Map<String, Object>> like(@Valid @RequestBody LikeRequest request) {
        return ResponseEntity.ok(likeService.like(
                AuthUtils.requireCurrentUser().getId(), request.targetType(), request.targetId()
        ));
    }

    @DeleteMapping
    public ResponseEntity<Map<String, Object>> unlike(
            @RequestParam String targetType,
            @RequestParam String targetId
    ) {
        return ResponseEntity.ok(likeService.unlike(
                AuthUtils.requireCurrentUser().getId(), targetType, targetId
        ));
    }
}

