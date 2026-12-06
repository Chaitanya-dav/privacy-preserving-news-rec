# Security & Privacy Architecture

## 1. Data Flow Boundaries

| Service | Data Sent / Processed | Data NOT Sent |
|---|---|---|
| **React Frontend → Spring Boot** | Registration/login credentials, session cookie, posts, comments, likes, follows, bookmarks, privacy settings | N/A |
| **Spring Boot → MongoDB** | Hashed passwords (BCrypt cost 12), user profiles, social graph, posts, comments, likes, bookmarks, notifications, revoked JWT `jti`s, optional 30-day TTL reading interactions | Raw plaintext passwords |
| **Spring Boot → Flask ML Service** | Pseudonymous article IDs (`history`), `preferred_categories`, `top_k` | **Never** emails, usernames, user IDs, passwords, or JWTs |

## 2. Authentication & Access Control

- **Password storage**: BCrypt (`BCryptPasswordEncoder(12)`).
- **Session transport**: HS256 JWT stored in an `HttpOnly`, `SameSite=Lax` cookie (`newsrec_token`, `Secure` configurable via `JWT_COOKIE_SECURE=true` in HTTPS production).
- **Token revocation**: `POST /api/auth/logout` stores the JWT `jti` in MongoDB `revoked_tokens` with a TTL index matching token expiration; `JwtAuthenticationFilter` rejects revoked tokens.
- **Authorization**: Every mutation checks resource ownership (`post.authorId`, `comment.authorId`, `bookmark.userId`, `notification.recipientId`) and returns `403 Forbidden` or `404` on unauthorized cross-user access. `PRIVATE` profiles restrict bio, preferred topics, and posts to approved followers and the owner.

## 3. User Privacy Controls & Retention

- `allowPersonalizedRecommendations`: When disabled, Spring Boot skips ML recommendation calls and returns non-personalized catalogue articles (`mode: personalization_disabled`).
- `storeReadingHistory`: When disabled, reading interactions are not persisted to MongoDB and any previously stored `reading_interactions` for that user are deleted immediately.
- **Retention**: `reading_interactions` carries a MongoDB TTL index (`expireAfter = "30d"`), and users can clear all history immediately via `DELETE /api/privacy/history`.

## 4. Federated Learning & Privacy Verification (Research Pipeline)

Inspected directly in `federated/` and `privacy/`:

- **Client Execution Model**: `federated/train.py` runs an **in-process, single-machine Flower client simulation** (`FederatedServer` iterates over `FlowerNewsClient` instances in memory), not separate physical mobile devices communicating over network transport.
- **FedAvg Aggregation**: `fedavg_aggregate` computes sample-weighted averages across participating clients (`num_samples / total_samples`).
- **Differential Privacy (`privacy/differential_privacy.py`)**:
  - `clip_parameter_update` applies global L2 norm clipping (`clip_norm`, default `1.0`) per client parameter update.
  - `add_gaussian_noise` adds zero-mean Gaussian noise `N(0, sigma^2 I)` where `sigma = clip_norm * noise_multiplier`.
  - `estimate_cumulative_epsilon` provides an approximate composition estimate; it is **not** formal per-sample Opacus DP-SGD accounting.
  - Configured via `configs/privacy_config.yaml` (`differential_privacy.enabled: false` by default).
- **Secure Aggregation (`privacy/secure_aggregation.py`)**:
  - `PairwiseMaskingSecAgg` simulates zero-sum pairwise additive masking in memory so masks algebraically cancel across participating clients.
  - `ShamirSecretSharing` implements finite-field `(k, n)` threshold secret sharing (`split_secret`, `reconstruct_secret`) as a standalone module, but interactive dropout recovery is **not** wired into `FederatedServer` rounds.
- **Important Honesty Note**: Enabling `configs/privacy_config.yaml` provides simulated update-level DP and in-memory masking for research benchmarking. It should **not** be marketed as end-to-end cryptographic multi-party computation or hardware-enforced user-device privacy.

## 5. Enabling Privacy Modules in Offline Federated Training

Edit `configs/privacy_config.yaml`:

```yaml
secure_aggregation:
  enabled: true
differential_privacy:
  enabled: true
  clip_norm: 1.0
  noise_multiplier: 0.05
  target_delta: 0.00001
```

Then run offline training from the repository root:

```powershell
python -m federated.train --config configs/federated_config.yaml --privacy-config configs/privacy_config.yaml --rounds 5
```

