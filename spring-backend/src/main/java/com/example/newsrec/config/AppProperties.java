package com.example.newsrec.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private MlService mlService = new MlService();
    private Cors cors = new Cors();
    private Storage storage = new Storage();

    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public MlService getMlService() { return mlService; }
    public void setMlService(MlService mlService) { this.mlService = mlService; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Storage getStorage() { return storage; }
    public void setStorage(Storage storage) { this.storage = storage; }

    public static class Jwt {
        private String secret;
        private long expirationMs = 86400000L;
        private String cookieName = "newsrec_token";
        private boolean cookieSecure = false;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getExpirationMs() { return expirationMs; }
        public void setExpirationMs(long expirationMs) { this.expirationMs = expirationMs; }
        public String getCookieName() { return cookieName; }
        public void setCookieName(String cookieName) { this.cookieName = cookieName; }
        public boolean isCookieSecure() { return cookieSecure; }
        public void setCookieSecure(boolean cookieSecure) { this.cookieSecure = cookieSecure; }
    }

    public static class MlService {
        private String baseUrl = "http://localhost:5000";
        private int connectTimeoutMs = 3000;
        private int readTimeoutMs = 5000;

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
        public int getConnectTimeoutMs() { return connectTimeoutMs; }
        public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
        public int getReadTimeoutMs() { return readTimeoutMs; }
        public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
    }

    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");

        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Storage {
        private String uploadDir = "uploads";
        private String cloudinaryCloudName = "";
        private String cloudinaryApiKey = "";
        private String cloudinaryApiSecret = "";

        public String getUploadDir() { return uploadDir; }
        public void setUploadDir(String uploadDir) { this.uploadDir = uploadDir; }
        public String getCloudinaryCloudName() { return cloudinaryCloudName; }
        public void setCloudinaryCloudName(String cloudinaryCloudName) { this.cloudinaryCloudName = cloudinaryCloudName; }
        public String getCloudinaryApiKey() { return cloudinaryApiKey; }
        public void setCloudinaryApiKey(String cloudinaryApiKey) { this.cloudinaryApiKey = cloudinaryApiKey; }
        public String getCloudinaryApiSecret() { return cloudinaryApiSecret; }
        public void setCloudinaryApiSecret(String cloudinaryApiSecret) { this.cloudinaryApiSecret = cloudinaryApiSecret; }

        public boolean isCloudinaryConfigured() {
            return cloudinaryCloudName != null && !cloudinaryCloudName.isBlank()
                    && cloudinaryApiKey != null && !cloudinaryApiKey.isBlank()
                    && cloudinaryApiSecret != null && !cloudinaryApiSecret.isBlank();
        }
    }
}
