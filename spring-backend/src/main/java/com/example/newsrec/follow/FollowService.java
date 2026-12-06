package com.example.newsrec.follow;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.notification.NotificationService;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserDtos.UserSummaryDto;
import com.example.newsrec.user.UserRepository;
import com.example.newsrec.user.UserService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final NotificationService notificationService;

    public FollowService(
            FollowRepository followRepository,
            UserRepository userRepository,
            UserService userService,
            NotificationService notificationService
    ) {
        this.followRepository = followRepository;
        this.userRepository = userRepository;
        this.userService = userService;
        this.notificationService = notificationService;
    }

    public Map<String, Object> follow(String currentUserId, String targetUsername) {
        User target = userService.findByUsernameOrThrow(targetUsername);
        if (currentUserId.equals(target.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        }

        if (!followRepository.existsByFollowerIdAndFollowingId(currentUserId, target.getId())) {
            try {
                followRepository.save(new Follow(currentUserId, target.getId()));
                User actor = userService.findByIdOrThrow(currentUserId);
                actor.setFollowingCount(actor.getFollowingCount() + 1);
                target.setFollowersCount(target.getFollowersCount() + 1);
                userRepository.save(actor);
                userRepository.save(target);
                notificationService.notify(
                        actor, target.getId(), "FOLLOW", "USER", actor.getUsername(),
                        actor.getName() + " started following you"
                );
            } catch (DuplicateKeyException ignored) {
                // Idempotent duplicate follow protection
            }
        }

        User refreshedTarget = userService.findByIdOrThrow(target.getId());
        return Map.of(
                "username", refreshedTarget.getUsername(),
                "following", true,
                "followersCount", refreshedTarget.getFollowersCount()
        );
    }

    public Map<String, Object> unfollow(String currentUserId, String targetUsername) {
        User target = userService.findByUsernameOrThrow(targetUsername);
        followRepository.findByFollowerIdAndFollowingId(currentUserId, target.getId()).ifPresent(existing -> {
            followRepository.delete(existing);
            User actor = userService.findByIdOrThrow(currentUserId);
            actor.setFollowingCount(Math.max(0, actor.getFollowingCount() - 1));
            target.setFollowersCount(Math.max(0, target.getFollowersCount() - 1));
            userRepository.save(actor);
            userRepository.save(target);
        });

        User refreshedTarget = userService.findByIdOrThrow(target.getId());
        return Map.of(
                "username", refreshedTarget.getUsername(),
                "following", false,
                "followersCount", refreshedTarget.getFollowersCount()
        );
    }

    public List<UserSummaryDto> listFollowers(String username, String viewerId, int page, int size) {
        User target = userService.findByUsernameOrThrow(username);
        List<Follow> follows = followRepository.findByFollowingIdOrderByCreatedAtDesc(
                target.getId(), PageRequest.of(Math.max(0, page - 1), Math.min(50, Math.max(1, size)))
        );
        List<String> ids = follows.stream().map(Follow::getFollowerId).toList();
        List<User> users = userRepository.findAllById(ids);
        return userService.toSummaries(users, viewerId);
    }

    public List<UserSummaryDto> listFollowing(String username, String viewerId, int page, int size) {
        User target = userService.findByUsernameOrThrow(username);
        List<Follow> follows = followRepository.findByFollowerIdOrderByCreatedAtDesc(
                target.getId(), PageRequest.of(Math.max(0, page - 1), Math.min(50, Math.max(1, size)))
        );
        List<String> ids = follows.stream().map(Follow::getFollowingId).toList();
        List<User> users = userRepository.findAllById(ids);
        return userService.toSummaries(users, viewerId);
    }
}

