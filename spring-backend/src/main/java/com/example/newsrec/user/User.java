package com.example.newsrec.user;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "users")
public class User {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
    private String username;

    @Indexed(unique = true)
    private String email;

    private String passwordHash;
    private String profileImageUrl = "";
    private String bio = "";
    private List<String> preferredCategories = new ArrayList<>();
    private long followersCount = 0;
    private long followingCount = 0;
    private long postsCount = 0;
    private PrivacySettings privacySettings = new PrivacySettings();
    private String status = "ACTIVE";
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    public static class PrivacySettings {
        private boolean allowPersonalizedRecommendations = true;
        private boolean storeReadingHistory = true;
        private String profileVisibility = "PUBLIC"; // PUBLIC or PRIVATE

        public boolean isAllowPersonalizedRecommendations() { return allowPersonalizedRecommendations; }
        public void setAllowPersonalizedRecommendations(boolean allowPersonalizedRecommendations) {
            this.allowPersonalizedRecommendations = allowPersonalizedRecommendations;
        }
        public boolean isStoreReadingHistory() { return storeReadingHistory; }
        public void setStoreReadingHistory(boolean storeReadingHistory) {
            this.storeReadingHistory = storeReadingHistory;
        }
        public String getProfileVisibility() { return profileVisibility; }
        public void setProfileVisibility(String profileVisibility) { this.profileVisibility = profileVisibility; }
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getProfileImageUrl() { return profileImageUrl; }
    public void setProfileImageUrl(String profileImageUrl) { this.profileImageUrl = profileImageUrl; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public List<String> getPreferredCategories() { return preferredCategories; }
    public void setPreferredCategories(List<String> preferredCategories) { this.preferredCategories = preferredCategories; }
    public long getFollowersCount() { return followersCount; }
    public void setFollowersCount(long followersCount) { this.followersCount = followersCount; }
    public long getFollowingCount() { return followingCount; }
    public void setFollowingCount(long followingCount) { this.followingCount = followingCount; }
    public long getPostsCount() { return postsCount; }
    public void setPostsCount(long postsCount) { this.postsCount = postsCount; }
    public PrivacySettings getPrivacySettings() { return privacySettings; }
    public void setPrivacySettings(PrivacySettings privacySettings) { this.privacySettings = privacySettings; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}

