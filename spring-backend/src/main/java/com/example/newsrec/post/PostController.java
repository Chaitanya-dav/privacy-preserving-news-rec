package com.example.newsrec.post;

import com.example.newsrec.common.PageResponse;
import com.example.newsrec.post.PostDtos.*;
import com.example.newsrec.security.AuthUtils;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/posts")
public class PostController {

    private final PostService postService;
    private final MediaStorageService mediaStorageService;

    public PostController(PostService postService, MediaStorageService mediaStorageService) {
        this.postService = postService;
        this.mediaStorageService = mediaStorageService;
    }

    @PostMapping
    public ResponseEntity<PostResponse> create(@Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.createPost(AuthUtils.requireCurrentUser().getId(), request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        String url = mediaStorageService.storeImage(file);
        return ResponseEntity.ok(Map.of("imageUrl", url));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostResponse> getById(@PathVariable String id) {
        return ResponseEntity.ok(postService.getPost(id, AuthUtils.requireCurrentUser().getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PostResponse> update(@PathVariable String id, @Valid @RequestBody UpdatePostRequest request) {
        return ResponseEntity.ok(postService.updatePost(id, AuthUtils.requireCurrentUser().getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable String id) {
        postService.deletePost(id, AuthUtils.requireCurrentUser().getId());
        return ResponseEntity.ok(Map.of("message", "Post deleted"));
    }

    @GetMapping("/user/{username}")
    public ResponseEntity<PageResponse<PostResponse>> listByUser(
            @PathVariable String username,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(postService.listUserPosts(username, AuthUtils.requireCurrentUser().getId(), page, size));
    }
}

