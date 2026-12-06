package com.example.newsrec.user;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.follow.Follow;
import com.example.newsrec.follow.FollowRepository;
import com.example.newsrec.user.UserDtos.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;

    public UserService(UserRepository userRepository, FollowRepository followRepository) {
        this.userRepository = userRepository;
        this.followRepository = followRepository;
    }

    public UserSelfResponse toSelfResponse(User u) {
        User.PrivacySettings ps = u.getPrivacySettings() != null ? u.getPrivacySettings() : new User.PrivacySettings();
        return new UserSelfResponse(
                u.getId(),
                u.getName(),
                u.getUsername(),
                u.getEmail(),
                u.getProfileImageUrl(),
                u.getBio(),
                u.getPreferredCategories(),
                u.getFollowersCount(),
                u.getFollowingCount(),
                u.getPostsCount(),
                new PrivacySettingsDto(
                        ps.isAllowPersonalizedRecommendations(),
                        ps.isStoreReadingHistory(),
                        ps.getProfileVisibility()
                ),
                u.getCreatedAt()
        );
    }

    public UserPublicResponse toPublicResponse(User target, String viewerId) {
        boolean isOwner = viewerId != null && viewerId.equals(target.getId());
        boolean following = viewerId != null && !isOwner
                && followRepository.existsByFollowerIdAndFollowingId(viewerId, target.getId());
        boolean isPrivate = target.getPrivacySettings() != null
                && "PRIVATE".equalsIgnoreCase(target.getPrivacySettings().getProfileVisibility())
                && !isOwner && !following;

        return new UserPublicResponse(
                target.getId(),
                target.getName(),
                target.getUsername(),
                target.getProfileImageUrl(),
                isPrivate ? "" : target.getBio(),
                isPrivate ? List.of() : target.getPreferredCategories(),
                target.getFollowersCount(),
                target.getFollowingCount(),
                target.getPostsCount(),
                following,
                isPrivate,
                target.getCreatedAt()
        );
    }

    public UserSelfResponse getSelf(String userId) {
        User user = findByIdOrThrow(userId);
        return toSelfResponse(user);
    }

    public UserPublicResponse getPublicProfile(String username, String viewerId) {
        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return toPublicResponse(user, viewerId);
    }

    public UserSelfResponse updateProfile(String userId, UpdateProfileRequest req) {
        User user = findByIdOrThrow(userId);
        if (req.name() != null && !req.name().isBlank()) {
            user.setName(req.name().trim());
        }
        if (req.bio() != null) {
            user.setBio(req.bio().trim());
        }
        if (req.preferredCategories() != null) {
            List<String> normalized = req.preferredCategories().stream()
                    .filter(Objects::nonNull)
                    .map(s -> s.trim().toLowerCase(Locale.ROOT))
                    .filter(s -> !s.isEmpty())
                    .distinct()
                    .limit(10)
                    .toList();
            user.setPreferredCategories(normalized);
        }
        if (req.profileImageUrl() != null) {
            user.setProfileImageUrl(req.profileImageUrl().trim());
        }
        user.setUpdatedAt(Instant.now());
        return toSelfResponse(userRepository.save(user));
    }

    public List<UserSummaryDto> searchUsers(String query, String viewerId, int limit) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String safeRegex = ".*" + Pattern.quote(query.trim()) + ".*";
        List<User> users = userRepository.searchByUsernameOrName(safeRegex, PageRequest.of(0, Math.min(25, Math.max(1, limit))));
        return toSummaries(users, viewerId);
    }

    public List<UserSummaryDto> suggestedUsers(String viewerId, int limit) {
        Set<String> alreadyFollowing = followRepository.findByFollowerId(viewerId)
                .stream()
                .map(Follow::getFollowingId)
                .collect(Collectors.toSet());
        List<User> candidates = userRepository.findByIdNotOrderByFollowersCountDesc(
                viewerId, PageRequest.of(0, Math.min(30, limit + 15))
        );
        List<User> filtered = candidates.stream()
                .filter(u -> !alreadyFollowing.contains(u.getId()))
                .limit(limit)
                .toList();
        return toSummaries(filtered, viewerId);
    }

    public List<UserSummaryDto> toSummaries(List<User> users, String viewerId) {
        Set<String> followingIds = viewerId == null ? Set.of() :
                followRepository.findByFollowerId(viewerId).stream()
                        .map(Follow::getFollowingId)
                        .collect(Collectors.toSet());
        return users.stream()
                .map(u -> new UserSummaryDto(
                        u.getId(),
                        u.getName(),
                        u.getUsername(),
                        u.getProfileImageUrl(),
                        u.getBio(),
                        u.getFollowersCount(),
                        followingIds.contains(u.getId())
                ))
                .toList();
    }

    public User findByIdOrThrow(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public User findByUsernameOrThrow(String username) {
        return userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}

