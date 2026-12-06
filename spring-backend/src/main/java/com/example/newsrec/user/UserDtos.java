package com.example.newsrec.user;

import java.time.Instant;
import java.util.List;

public final class UserDtos {
    private UserDtos() {}

    public record PrivacySettingsDto(
            boolean allowPersonalizedRecommendations,
            boolean storeReadingHistory,
            String profileVisibility
    ) {}

    public record UserSelfResponse(
            String id,
            String name,
            String username,
            String email,
            String profileImageUrl,
            String bio,
            List<String> preferredCategories,
            long followersCount,
            long followingCount,
            long postsCount,
            PrivacySettingsDto privacySettings,
            Instant createdAt
    ) {}

    public record UserPublicResponse(
            String id,
            String name,
            String username,
            String profileImageUrl,
            String bio,
            List<String> preferredCategories,
            long followersCount,
            long followingCount,
            long postsCount,
            boolean followingByMe,
            boolean privateProfile,
            Instant createdAt
    ) {}

    public record UserSummaryDto(
            String id,
            String name,
            String username,
            String profileImageUrl,
            String bio,
            long followersCount,
            boolean followingByMe
    ) {}

    public record UpdateProfileRequest(
            @jakarta.validation.constraints.Size(min = 2, max = 60, message = "Name must be between 2 and 60 characters")
            String name,
            @jakarta.validation.constraints.Size(max = 280, message = "Bio must be at most 280 characters")
            String bio,
            List<String> preferredCategories,
            String profileImageUrl
    ) {}
}

