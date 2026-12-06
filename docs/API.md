# API Reference

All application endpoints are served by Spring Boot on `http://localhost:8080`. Interactive OpenAPI/Swagger docs are available at `/swagger-ui.html`.

## Authentication (`/api/auth`)
- `POST /api/auth/register` — Register user (`name`, `username`, `email`, `password`). Sets HTTP-only JWT cookie.
- `POST /api/auth/login` — Login with email or username (`identifier`, `password`). Sets HTTP-only JWT cookie.
- `POST /api/auth/logout` — Revokes active JWT (`jti` stored in `revoked_tokens`) and clears cookie.
- `GET /api/auth/me` — Returns authenticated user's self profile (`401` if unauthenticated).

## Users & Profiles (`/api/users`)
- `GET /api/users/me` — Current user profile.
- `PUT /api/users/me` — Update `name`, `bio`, `preferredCategories`, `profileImageUrl`.
- `POST /api/users/me/avatar` — Multipart image upload (`file`).
- `GET /api/users/search?q=` — Search readers by name or username.
- `GET /api/users/suggested` — Suggested accounts not yet followed.
- `GET /api/users/{username}` — Public profile (respects `PRIVATE` profile visibility).

## Feed & News (`/api/feed`, `/api/news`)
- `GET /api/feed?tab=for-you|following|latest&category=&q=&page=1&size=16` — Unified feed of social posts and news items.
- `GET /api/feed/trending` — Real category counts and top stories from the catalogue.
- `GET /api/news?category=&q=&page=1&per_page=20` — Paginated news catalogue from Flask ML service.
- `GET /api/news/categories` — Category counts.
- `GET /api/news/{newsId}` — Single article enriched with likes, comments, and bookmark state.
- `GET /api/news/images/{filename}` — Proxies article thumbnail from Flask ML service.
- `GET /api/news/metrics/summary` — Centralized vs federated training metrics summary.

## Recommendations (`/api/recommendations`)
- `GET /api/recommendations/for-you?topK=10` — Personalized stories via Flask ML service (with transparent fallback).
- `POST /api/recommendations/interactions` — Records `VIEW`, `CLICK`, `LIKE`, or `BOOKMARK` if `storeReadingHistory` is enabled.
- `GET /api/recommendations/demo` — Demo recommendations endpoint.

## Social Features
- **Posts (`/api/posts`)**: `POST /api/posts`, `POST /api/posts/upload`, `GET /api/posts/{id}`, `PUT /api/posts/{id}` (owner only), `DELETE /api/posts/{id}` (owner only), `GET /api/posts/user/{username}`.
- **Likes (`/api/likes`)**: `POST /api/likes` (`targetType`: `POST|NEWS`, `targetId`), `DELETE /api/likes?targetType=&targetId=`.
- **Comments (`/api/comments`)**: `GET /api/comments?targetType=&targetId=&page=1&size=15`, `POST /api/comments`, `PUT /api/comments/{id}` (owner only), `DELETE /api/comments/{id}` (owner only).
- **Follows (`/api/follows`)**: `POST /api/follows/{username}`, `DELETE /api/follows/{username}`, `GET /api/follows/{username}/followers`, `GET /api/follows/{username}/following`.
- **Bookmarks (`/api/bookmarks`)**: `GET /api/bookmarks`, `POST /api/bookmarks`, `DELETE /api/bookmarks/{newsId}`.
- **Notifications (`/api/notifications`)**: `GET /api/notifications`, `GET /api/notifications/unread-count`, `POST /api/notifications/{id}/read`, `POST /api/notifications/read-all`.

## Privacy (`/api/privacy`)
- `GET /api/privacy/settings`, `PUT /api/privacy/settings`
- `GET /api/privacy/history`, `DELETE /api/privacy/history`
- `GET /api/privacy/architecture`

## Internal Flask ML Endpoints (`ML_SERVICE_BASE_URL`, default `http://localhost:5000`)
- `GET /api/health`
- `GET /api/news/`, `GET /api/news/categories`, `GET /api/news/<news_id>`, `GET /api/news/images/<filename>`
- `POST /api/recommend/`, `GET /api/recommend/demo`
- `GET /api/metrics/`, `GET /api/metrics/centralized`, `GET /api/metrics/federated`, `GET /api/metrics/summary`

