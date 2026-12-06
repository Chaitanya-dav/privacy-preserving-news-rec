package com.example.newsrec.recommendation;

import com.example.newsrec.recommendation.RecommendationDtos.*;
import com.example.newsrec.security.AuthUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/for-you")
    public ResponseEntity<RecommendationFeedResponse> forYou(@RequestParam(defaultValue = "10") int topK) {
        return ResponseEntity.ok(
                recommendationService.getRecommendationsForUser(AuthUtils.requireCurrentUser().getId(), topK)
        );
    }

    @PostMapping("/interactions")
    public ResponseEntity<Map<String, String>> recordInteraction(@Valid @RequestBody RecordInteractionRequest request) {
        recommendationService.recordInteraction(AuthUtils.requireCurrentUser().getId(), request);
        return ResponseEntity.ok(Map.of("message", "Interaction recorded"));
    }

    @GetMapping("/demo")
    public ResponseEntity<RecommendationFeedResponse> demo() {
        return ResponseEntity.ok(recommendationService.getDemoRecommendations());
    }
}

