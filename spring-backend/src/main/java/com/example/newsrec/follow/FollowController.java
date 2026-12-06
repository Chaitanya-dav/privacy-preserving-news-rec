package com.example.newsrec.follow;

import com.example.newsrec.security.AuthUtils;
import com.example.newsrec.user.UserDtos.UserSummaryDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/follows")
public class FollowController {

    private final FollowService followService;

    public FollowController(FollowService followService) {
        this.followService = followService;
    }

    @PostMapping("/{username}")
    public ResponseEntity<Map<String, Object>> follow(@PathVariable String username) {
        return ResponseEntity.ok(followService.follow(AuthUtils.requireCurrentUser().getId(), username));
    }

    @DeleteMapping("/{username}")
    public ResponseEntity<Map<String, Object>> unfollow(@PathVariable String username) {
        return ResponseEntity.ok(followService.unfollow(AuthUtils.requireCurrentUser().getId(), username));
    }

    @GetMapping("/{username}/followers")
    public ResponseEntity<List<UserSummaryDto>> followers(
            @PathVariable String username,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(followService.listFollowers(username, AuthUtils.requireCurrentUser().getId(), page, size));
    }

    @GetMapping("/{username}/following")
    public ResponseEntity<List<UserSummaryDto>> following(
            @PathVariable String username,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(followService.listFollowing(username, AuthUtils.requireCurrentUser().getId(), page, size));
    }
}

