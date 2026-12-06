package com.example.newsrec.privacy;

import jakarta.validation.constraints.Pattern;

import java.time.Instant;
import java.util.List;

public final class PrivacyDtos {
    private PrivacyDtos() {}

    public record UpdatePrivacySettingsRequest(
            Boolean allowPersonalizedRecommendations,
            Boolean storeReadingHistory,
            @Pattern(regexp = "^(PUBLIC|PRIVATE)$", message = "profileVisibility must be PUBLIC or PRIVATE")
            String profileVisibility
    ) {}

    public record PrivacySettingsResponse(
            boolean allowPersonalizedRecommendations,
            boolean storeReadingHistory,
            String profileVisibility,
            long storedInteractionsCount,
            String retentionPolicy
    ) {}

    public record ReadingHistoryItem(
            String id,
            String newsId,
            String category,
            String interactionType,
            Instant createdAt
    ) {}

    public record PrivacyArchitectureSummary(
            String mlTrainingMode,
            String dataSentToMlService,
            String dataRetainedInMongo,
            List<String> verifiedMechanisms,
            List<String> limitations
    ) {}
}

