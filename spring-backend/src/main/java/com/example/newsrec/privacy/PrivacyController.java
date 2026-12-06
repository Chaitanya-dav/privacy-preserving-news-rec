package com.example.newsrec.privacy;

import com.example.newsrec.privacy.PrivacyDtos.*;
import com.example.newsrec.security.AuthUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/privacy")
public class PrivacyController {

    private final PrivacyService privacyService;

    public PrivacyController(PrivacyService privacyService) {
        this.privacyService = privacyService;
    }

    @GetMapping("/settings")
    public ResponseEntity<PrivacySettingsResponse> getSettings() {
        return ResponseEntity.ok(privacyService.getSettings(AuthUtils.requireCurrentUser().getId()));
    }

    @PutMapping("/settings")
    public ResponseEntity<PrivacySettingsResponse> updateSettings(@Valid @RequestBody UpdatePrivacySettingsRequest request) {
        return ResponseEntity.ok(privacyService.updateSettings(AuthUtils.requireCurrentUser().getId(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ReadingHistoryItem>> getHistory(@RequestParam(defaultValue = "30") int limit) {
        return ResponseEntity.ok(privacyService.getReadingHistory(AuthUtils.requireCurrentUser().getId(), limit));
    }

    @DeleteMapping("/history")
    public ResponseEntity<Map<String, String>> clearHistory() {
        privacyService.clearReadingHistory(AuthUtils.requireCurrentUser().getId());
        return ResponseEntity.ok(Map.of("message", "Reading history deleted"));
    }

    @GetMapping("/architecture")
    public ResponseEntity<PrivacyArchitectureSummary> architecture() {
        return ResponseEntity.ok(privacyService.getArchitectureSummary());
    }
}

