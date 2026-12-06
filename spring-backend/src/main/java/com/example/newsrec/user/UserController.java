package com.example.newsrec.user;

import com.example.newsrec.post.MediaStorageService;
import com.example.newsrec.security.AuthUtils;
import com.example.newsrec.user.UserDtos.*;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final MediaStorageService mediaStorageService;

    public UserController(UserService userService, MediaStorageService mediaStorageService) {
        this.userService = userService;
        this.mediaStorageService = mediaStorageService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserSelfResponse> getMe() {
        return ResponseEntity.ok(userService.getSelf(AuthUtils.requireCurrentUser().getId()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserSelfResponse> updateMe(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(AuthUtils.requireCurrentUser().getId(), request));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserSelfResponse> uploadAvatar(@RequestParam("file") MultipartFile file) {
        String url = mediaStorageService.storeImage(file);
        return ResponseEntity.ok(userService.updateProfile(
                AuthUtils.requireCurrentUser().getId(),
                new UpdateProfileRequest(null, null, null, url)
        ));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UserSummaryDto>> search(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "10") int limit
    ) {
        return ResponseEntity.ok(userService.searchUsers(q, AuthUtils.requireCurrentUser().getId(), limit));
    }

    @GetMapping("/suggested")
    public ResponseEntity<List<UserSummaryDto>> suggested(@RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(userService.suggestedUsers(AuthUtils.requireCurrentUser().getId(), limit));
    }

    @GetMapping("/{username}")
    public ResponseEntity<UserPublicResponse> getProfile(@PathVariable String username) {
        return ResponseEntity.ok(userService.getPublicProfile(username, AuthUtils.requireCurrentUser().getId()));
    }
}

