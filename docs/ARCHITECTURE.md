# System Architecture

## 1. Overview

The platform is separated into three independent tiers:

```text
React + Vite Frontend (Port 5173 / 3000)
        │  HTTPS / JSON + HTTP-only JWT Cookie
        ▼
Java Spring Boot API (Port 8080) ────────────────► MongoDB (Users, Posts, Social Graph, Interactions)
        │  Internal REST (ML_SERVICE_BASE_URL, pseudonymous news IDs only)
        ▼
Python Flask ML Service (Port 5000) ─────────────► MultimodalNewsRecommender + MIND Catalogue
                                                   (Centralized / Federated offline training separate)
```

## 2. Responsibilities

### React + Vite Frontend (`frontend/`)
- Responsive social-news experience adapting across mobile (`< 768px` bottom navigation + top bar), tablet (`768px–1279px` left sidebar + centered feed), and desktop (`>= 1280px` three-column layout with search, trending categories, and suggested readers).
- Routes: `/login`, `/register`, `/`, `/feed`, `/following`, `/explore`, `/bookmarks`, `/notifications`, `/profile/:username`, `/settings`, `/news/:id`, `/create-post`.
- Communicates exclusively with Spring Boot via `/api/*` (proxied in Vite dev and Nginx prod so cookies remain same-origin).

### Spring Boot Application Backend (`spring-backend/`)
- **Security**: BCrypt password hashing (cost 12), HS256 JWT stored in HTTP-only `SameSite=Lax` cookie, MongoDB TTL `revoked_tokens` table for server-side logout revocation, strict ownership validation on posts, comments, bookmarks, and notifications.
- **Persistence (MongoDB)**: Collections `users`, `posts`, `comments`, `likes`, `follows`, `bookmarks`, `notifications`, `reading_interactions` (30-day TTL), and `revoked_tokens` (auto-expiring TTL).
- **ML Orchestration**: `NewsService` and `RecommendationService` call Flask over `RestClient` with configurable connect/read timeouts and transparent catalogue/category fallbacks if Flask or `.pt` checkpoints are unavailable.
- **Media Storage**: Configurable Cloudinary upload (`CLOUDINARY_*`) or validated local storage (`UPLOAD_DIR`) served via `/api/uploads/{filename}`.

### Python Flask ML Service (`backend/` + research packages)
- Preserves the existing `models/`, `preprocessing/`, `centralized/`, `federated/`, `privacy/`, and `evaluation/` research modules.
- Exposes news catalogue, local thumbnail images (`/api/news/images/<filename>`), training metrics (`/api/metrics/*`), and neural recommendation inference (`/api/recommend/`).
- Keeps expensive centralized/federated training strictly offline via CLI (`python -m centralized.train`, `python -m federated.train`).

