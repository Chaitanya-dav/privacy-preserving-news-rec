package com.example.newsrec.privacy;

import com.example.newsrec.privacy.PrivacyDtos.*;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserRepository;
import com.example.newsrec.user.UserService;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class PrivacyService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final ReadingInteractionRepository interactionRepository;

    public PrivacyService(
            UserService userService,
            UserRepository userRepository,
            ReadingInteractionRepository interactionRepository
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.interactionRepository = interactionRepository;
    }

    public PrivacySettingsResponse getSettings(String userId) {
        User user = userService.findByIdOrThrow(userId);
        User.PrivacySettings ps = user.getPrivacySettings() != null
                ? user.getPrivacySettings()
                : new User.PrivacySettings();
        long count = interactionRepository.countByUserId(userId);
        return new PrivacySettingsResponse(
                ps.isAllowPersonalizedRecommendations(),
                ps.isStoreReadingHistory(),
                ps.getProfileVisibility(),
                count,
                "Reading interactions expire automatically after 30 days and can be cleared anytime."
        );
    }

    public PrivacySettingsResponse updateSettings(String userId, UpdatePrivacySettingsRequest req) {
        User user = userService.findByIdOrThrow(userId);
        User.PrivacySettings ps = user.getPrivacySettings() != null
                ? user.getPrivacySettings()
                : new User.PrivacySettings();

        if (req.allowPersonalizedRecommendations() != null) {
            ps.setAllowPersonalizedRecommendations(req.allowPersonalizedRecommendations());
        }
        if (req.storeReadingHistory() != null) {
            ps.setStoreReadingHistory(req.storeReadingHistory());
            if (!req.storeReadingHistory()) {
                interactionRepository.deleteByUserId(userId);
            }
        }
        if (req.profileVisibility() != null) {
            ps.setProfileVisibility(req.profileVisibility());
        }
        user.setPrivacySettings(ps);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return getSettings(userId);
    }

    public void recordInteractionIfPermitted(String userId, String newsId, String category, String type) {
        User user = userService.findByIdOrThrow(userId);
        User.PrivacySettings ps = user.getPrivacySettings();
        if (ps != null && !ps.isStoreReadingHistory()) {
            return;
        }
        ReadingInteraction interaction = new ReadingInteraction();
        interaction.setUserId(userId);
        interaction.setNewsId(newsId);
        interaction.setCategory(category != null ? category : "");
        interaction.setInteractionType(type != null ? type : "VIEW");
        interaction.setCreatedAt(Instant.now());
        interactionRepository.save(interaction);
    }

    public List<ReadingHistoryItem> getReadingHistory(String userId, int limit) {
        return interactionRepository.findByUserIdOrderByCreatedAtDesc(
                        userId, PageRequest.of(0, Math.min(50, Math.max(1, limit)))
                ).stream()
                .map(r -> new ReadingHistoryItem(r.getId(), r.getNewsId(), r.getCategory(), r.getInteractionType(), r.getCreatedAt()))
                .toList();
    }

    public void clearReadingHistory(String userId) {
        interactionRepository.deleteByUserId(userId);
    }

    public PrivacyArchitectureSummary getArchitectureSummary() {
        return new PrivacyArchitectureSummary(
                "Offline simulated Flower FedAvg training (decoupled from live web requests)",
                "Only pseudonymous article IDs (history) and category preferences are sent to the Flask ML service; emails, names, passwords, and tokens are never transmitted.",
                "MongoDB stores user accounts, social interactions, privacy preferences, and optional 30-day TTL reading interactions.",
                List.of(
                        "BCrypt password hashing (cost 12) + HTTP-only JWT cookie + server-side logout revocation",
                        "User-controlled personalization & reading-history opt-out with one-click history deletion",
                        "Offline FedAvg simulation with optional update clipping, Gaussian DP noise, and pairwise masking modules"
                ),
                List.of(
                        "Flower training runs as an offline single-process client simulation rather than distributed mobile devices",
                        "Differential privacy and secure aggregation are configurable research modules for offline FL rounds, not hardware-enforced cryptographic MPC in live web requests"
                )
        );
    }
}

