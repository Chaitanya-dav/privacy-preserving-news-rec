package com.example.newsrec.post;

import com.example.newsrec.common.ApiException;
import com.example.newsrec.config.AppProperties;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class MediaStorageService {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_MIME = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/gif"
    );

    private final AppProperties properties;
    private final RestClient externalRestClient;
    private final Path uploadRoot;

    public MediaStorageService(AppProperties properties, RestClient externalRestClient) {
        this.properties = properties;
        this.externalRestClient = externalRestClient;
        this.uploadRoot = Paths.get(properties.getStorage().getUploadDir()).toAbsolutePath().normalize();
    }

    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Image file is required");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Image size must not exceed 5MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME.contains(contentType.toLowerCase())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only JPEG, PNG, WebP, and GIF images are allowed");
        }

        if (properties.getStorage().isCloudinaryConfigured()) {
            return uploadToCloudinary(file);
        }
        return saveLocally(file, contentType);
    }

    private String saveLocally(MultipartFile file, String contentType) {
        String ext = switch (contentType.toLowerCase()) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
        String filename = UUID.randomUUID() + ext;
        try {
            Files.createDirectories(uploadRoot);
            Path target = uploadRoot.resolve(filename).normalize();
            if (!target.startsWith(uploadRoot)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid target path");
            }
            Files.write(target, file.getBytes());
            return "/api/uploads/" + filename;
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded image");
        }
    }

    @SuppressWarnings("unchecked")
    private String uploadToCloudinary(MultipartFile file) {
        AppProperties.Storage cfg = properties.getStorage();
        long timestamp = Instant.now().getEpochSecond();
        String toSign = "timestamp=" + timestamp + cfg.getCloudinaryApiSecret();
        String signature = sha1Hex(toSign);

        try {
            byte[] bytes = file.getBytes();
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload.jpg";
                }
            });
            body.add("api_key", cfg.getCloudinaryApiKey());
            body.add("timestamp", String.valueOf(timestamp));
            body.add("signature", signature);

            String endpoint = "https://api.cloudinary.com/v1_1/" + cfg.getCloudinaryCloudName() + "/image/upload";
            Map<String, Object> resp = externalRestClient.post()
                    .uri(endpoint)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (resp != null && resp.get("secure_url") != null) {
                return String.valueOf(resp.get("secure_url"));
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Image upload provider returned no URL");
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to read uploaded image");
        }
    }

    public Path resolveLocalFile(String filename) {
        if (!filename.matches("^[a-zA-Z0-9_-]+\\.(jpg|png|webp|gif)$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid filename");
        }
        Path resolved = uploadRoot.resolve(filename).normalize();
        if (!resolved.startsWith(uploadRoot) || !Files.exists(resolved)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "File not found");
        }
        return resolved;
    }

    private String sha1Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 unavailable", e);
        }
    }
}

