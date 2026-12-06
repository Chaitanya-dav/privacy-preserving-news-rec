package com.example.newsrec.common;

import com.example.newsrec.news.NewsDtos.MlHealthResponse;
import com.example.newsrec.news.NewsService;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final MongoTemplate mongoTemplate;
    private final NewsService newsService;

    public HealthController(MongoTemplate mongoTemplate, NewsService newsService) {
        this.mongoTemplate = mongoTemplate;
        this.newsService = newsService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        boolean mongoOk = false;
        try {
            mongoTemplate.executeCommand("{ ping: 1 }");
            mongoOk = true;
        } catch (Exception ignored) {}

        MlHealthResponse mlHealth = newsService.getMlHealth();
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("status", "ok");
        resp.put("service", "spring-backend");
        resp.put("timestamp", Instant.now().toString());
        resp.put("mongodb", mongoOk ? "up" : "down");
        resp.put("mlService", mlHealth);
        return ResponseEntity.ok(resp);
    }
}

