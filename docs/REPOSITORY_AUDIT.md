# Repository Audit & Baseline Report

**Audit Date:** 2026-12-06  
**Repository:** `privacy-preserving-news-rec`  
**Baseline Test Run:** `python -m pytest tests/ -q` → **35 passed in 38.15s** (0 failed, 0 skipped).

---

## 1. Executive Summary

The repository contains a complete academic Python research implementation for multimodal news recommendation (`models/`, `preprocessing/`, `centralized/`, `federated/`, `privacy/`, `evaluation/`), a lightweight Flask REST API (`backend/`), and a static single-page HTML/CSS/JS dashboard (`frontend/`).

While the core PyTorch/Flower/NumPy research modules are well-structured and pass all 35 existing unit tests, several gaps prevent the repository from acting as a production-ready social-news application or even running full ML inference out-of-the-box:

1. **No application database, authentication, or social layer** exists (no users, posts, likes, comments, bookmarks, follows, notifications, or persistent preferences).
2. **No `.pt` model checkpoints or precomputed embedding cache exist on disk** (`.gitignore` excludes `*.pt` and `data/`), so Flask inference currently returns `demo_category_fallback` over 12 hardcoded `DEMO_NEWS` items rather than neural ranking over the 100-article dataset.
3. **`backend/services/model_loader.py` has path and loading bugs** (`BASE_DIR` points to `backend/` instead of repo root; `_load_embedding_cache` instantiates `MultimodalEmbeddingCache(...)` without calling `.load()`).
4. **Privacy modules (`privacy/differential_privacy.py`, `privacy/secure_aggregation.py`) are implemented but not wired into `federated/train.py`**, and have no dedicated unit tests.
5. **`frontend/js/dashboard.js` contains duplicate function definitions** (`loadNews`, `renderRecommendations`) and an undefined helper call (`escHtml`), plus hardcoded `http://localhost:5000/api`.

---

## 2. Actual Directory Structure

```text
privacy-preserving-news-rec/
├── backend/
│   ├── app.py                        # Flask app factory (CORS enabled, blueprints registered)
│   ├── data/
│   │   ├── raw/                      # Synthetic demo MIND TSVs + 100 generated JPG images (N00001..N00100)
│   │   └── processed/                # news_parsed.tsv (100 rows), vocabularies.json, train_samples.json, dev_sessions.json
│   ├── routes/
│   │   ├── metrics.py                # /api/metrics/*
│   │   ├── news.py                   # /api/news/*
│   │   └── recommend.py              # /api/recommend/*
│   └── services/
│       ├── demo_news.py              # 12 hardcoded fallback articles (DEMO001..DEMO012)
│       ├── model_loader.py           # Checkpoint + cache + vocab loader (contains path/load bugs)
│       └── recommender_service.py    # PyTorch session_forward ranking service
├── centralized/
│   ├── train.py                      # CLI entrypoint for centralized training
│   └── trainer.py                    # CentralizedTrainer (AdamW, CosineAnnealingLR, BCEWithLogitsLoss)
├── configs/
│   ├── base_config.yaml              # Paths ("data/..."), model dims (768/512 -> 256, mean pooling)
│   ├── federated_config.yaml         # 5 clients, 10 rounds, user_dirichlet (alpha=0.5)
│   └── privacy_config.yaml           # SecAgg enabled=true, DP enabled=false (clip_norm=1.0, noise_multiplier=0.05)
├── evaluation/
│   └── metrics.py                    # roc_auc_score_simple, mrr_score, ndcg_score, evaluate_impressions
├── federated/
│   ├── client.py                     # FlowerNewsClient (flwr.client.NumPyClient with fallback stub)
│   ├── partitioner.py                # FederatedDataPartitioner (user_uniform, user_dirichlet)
│   ├── server.py                     # FederatedServer + fedavg_aggregate
│   └── train.py                      # CLI entrypoint for simulated FL rounds
├── frontend/
│   ├── index.html                    # Single-page static dashboard (4 sections)
│   ├── css/dashboard.css             # Dark glassmorphism styles
│   └── js/dashboard.js               # Chart.js + fetch logic (with duplicate functions)
├── models/
│   ├── news_encoder.py               # TextEncoder, VisualEncoder, MultimodalNewsEncoder
│   ├── user_encoder.py               # AdditiveAttention, AttentiveUserEncoder, MeanUserEncoder
│   └── recommender.py                # MultimodalNewsRecommender (pointwise_forward, session_forward)
├── preprocessing/
│   ├── dataset.py                    # PyTorch Datasets & DataLoaders
│   ├── dataset_downloader.py         # MIND download + synthetic demo generator
│   ├── embedding_cache.py            # MultimodalEmbeddingCache (.precompute, .save, .load)
│   ├── mind_parser.py                # MIND TSV parser & 1:4 negative sampling
│   ├── multimodal_extractors.py      # TextFeatureExtractor, ImageFeatureExtractor, FallbackTokenizer
│   └── pipeline.py                   # End-to-end Phase 2 CLI pipeline
├── privacy/
│   ├── differential_privacy.py       # DifferentialPrivacyModule, clip_parameter_update, add_gaussian_noise
│   └── secure_aggregation.py         # PairwiseMaskingSecAgg, ShamirSecretSharing
├── results/
│   ├── checkpoints/
│   │   ├── centralized_training_history.json
│   │   └── federated_training_history.json
│   └── final_report.md               # Generated metrics report
├── tests/
│   ├── test_federated.py             # 6 tests
│   ├── test_models.py                # 20 tests
│   └── test_preprocessing.py         # 9 tests
├── generate_report.py
├── requirements.txt
├── verify_env.py
└── wsgi.py
```

*(Untracked local virtual environment `env_name/` also exists in the workspace.)*

---

## 3. Existing API Endpoints & Observed Contracts

Probed directly via Flask `app.test_client()` on baseline code:

| Method | Endpoint | Observed Response / Behavior |
|---|---|---|
| `GET` | `/api/health` | `200 OK`: `{"service": "news-rec-api", "status": "ok"}` |
| `GET` | `/api/news/` | `200 OK`: `{"source": "mind", "total": 100, "page": 1, "per_page": 20, "articles": [...]}` (query params: `category`, `q`, `page`, `per_page`). Note `image_url` is `""` for MIND rows because `news_parsed.tsv` has no `image_url` column and local images in `backend/data/raw/images/*.jpg` are not served. |
| `GET` | `/api/news/categories` | `200 OK`: `{"source": "mind", "categories": [{"category": ..., "count": ...}, ...]}` |
| `GET` | `/api/news/<news_id>` | `200 OK`: single article dict, or `404`: `{"error": "Article not found"}` |
| `POST` | `/api/recommend/` | Accepts `{"history": [...], "top_k": 10}`. Currently returns `{"mode": "demo_category_fallback", "notice": "...", "recommendations": [...]}` because `_model` is `None`. |
| `GET` | `/api/recommend/demo` | `200 OK`: `{"mode": "demo_category_fallback", "history_seed": ["DEMO001", "DEMO005"], "recommendations": [...]}` |
| `GET` | `/api/metrics/` | Currently returns `{}` because `model_loader.CHECKPOINT_DIR` resolves to `backend/results/checkpoints` instead of `results/checkpoints`. |
| `GET` | `/api/metrics/centralized` | Currently returns `{"centralized": []}` (same path bug). |
| `GET` | `/api/metrics/federated` | Currently returns `{"federated": []}` (same path bug). |
| `GET` | `/api/metrics/summary` | Currently returns `{}` (same path bug). |

---

## 4. Working vs. Broken / Incomplete Features

### Working
- **Models (`models/`)**: `TextEncoder`, `VisualEncoder`, `MultimodalNewsEncoder` (`concat_projection` & `attention_fusion`), `AttentiveUserEncoder`, `MeanUserEncoder`, `MultimodalNewsRecommender` (`pointwise_forward`, `session_forward`).
- **Preprocessing (`preprocessing/`)**: `MINDParser`, `TextFeatureExtractor` (HuggingFace `AutoTokenizer` with `FallbackTokenizer` fallback), `ImageFeatureExtractor` (ResNet-18 backbone), `MultimodalEmbeddingCache`, `MINDRecommendationDataset`, synthetic demo dataset generator.
- **Evaluation (`evaluation/metrics.py`)**: AUC (Wilcoxon-Mann-Whitney), MRR, nDCG@5, nDCG@10.
- **Federated Simulation (`federated/`)**: `FederatedDataPartitioner` (`user_uniform`, `user_dirichlet`), `FlowerNewsClient`, `FederatedServer` + `fedavg_aggregate`.
- **Flask News & Health routes**: `/api/health`, `/api/news/`, `/api/news/categories`, `/api/news/<id>` serve the 100 synthetic MIND articles from `backend/data/processed/news_parsed.tsv`.
- **Test Suite**: All 35 pytest cases pass (`test_preprocessing.py`: 9, `test_models.py`: 20, `test_federated.py`: 6).

### Broken, Disconnected, or Misaligned
1. **`backend/services/model_loader.py`**:
   - `BASE_DIR = Path(__file__).resolve().parents[1]` points to `backend/` instead of repo root (`parents[2]`), breaking `CHECKPOINT_DIR` (`results/checkpoints`) and `PROCESSED_DIR` if run from root `data/`.
   - `_load_embedding_cache` calls `MultimodalEmbeddingCache(cache_dir=str(cache_path), device=device)` instead of `MultimodalEmbeddingCache.load(cache_path)` and does not check whether `cache_path.exists()`.
   - Unused import `from torch._dynamo.package import cache_dir`.
   - Does not check for federated checkpoints (`best_federated_model.pt`, `last_federated_model.pt`) as fallback or configurable checkpoint selection.
2. **Missing `.pt` artifacts on disk**:
   - Neither `data/embeddings/multimodal_embeddings.pt` / `backend/data/embeddings/multimodal_embeddings.pt` nor `results/checkpoints/*.pt` exist on disk.
   - `configs/base_config.yaml` points to `data/raw`, `data/processed`, `data/embeddings`, whereas existing data is under `backend/data/`.
3. **Dataset Scale vs. Documentation**:
   - `README.md` and `results/final_report.md` reference "~65K articles / ~156K impressions", while actual files in `backend/data/` are 100 synthetic demo articles (`N00001`–`N00100`) and 50 synthetic users (`U0001`–`U0050`).
4. **Article Images**:
   - `backend/data/raw/images/N00001.jpg`–`N00100.jpg` exist locally, but `/api/news/` returns `image_url: ""` and Flask has no route serving these thumbnails.
5. **`frontend/js/dashboard.js`**:
   - Duplicate `loadNews()` and `renderRecommendations()` function declarations (latter overrides former, disabling pagination/search/category filter).
   - `escHtml` undefined reference in first `renderRecommendations()`.
   - Hardcoded `http://localhost:5000/api`.
6. **Privacy & Federated Learning Claims vs. Code**:
   - `federated/train.py` runs an **in-process single-machine simulation** looping over `FlowerNewsClient` instances — clients do not execute on separate devices or over network transport.
   - `federated/train.py` does **not** pass `privacy_pipeline` to `FederatedServer.fit_rounds(...)`, so neither `DifferentialPrivacyModule` nor `PairwiseMaskingSecAgg` runs during `python -m federated.train`.
   - `configs/privacy_config.yaml` has `differential_privacy.enabled: false`.
   - `DifferentialPrivacyModule.estimate_cumulative_epsilon` uses an approximate composition formula on client-level updates (not Opacus per-sample DP-SGD with tight Rényi DP accounting).
   - `PairwiseMaskingSecAgg` simulates additive zero-sum masking in memory in one function; `ShamirSecretSharing` is implemented in `privacy/secure_aggregation.py` but not integrated into `FederatedServer` dropout handling.
   - `TextFeatureExtractor.extract_embedding` uses a deterministic sinusoidal projection over token IDs (not DistilBERT transformer forward passes unless a `text_model` is explicitly passed to `MultimodalEmbeddingCache.precompute`).

---

## 5. Runtime Environment Inventory

Verified on this Windows 11 host:
- **Java**: `21.0.2` (Oracle JDK at `C:\Program Files\Java\jdk-21`)
- **Maven**: `3.9.6` (`D:\apache-maven-3.9.6`)
- **Node.js**: `v22.20.0` (`D:\node`)
- **Python**: Installed with PyTorch, TorchVision, Transformers, Flower (`flwr`), Flask, Flask-CORS, pytest
- **MongoDB**: MongoDB Server 8.2 installed (`C:\Program Files\MongoDB\Server\8.2\bin\mongod.exe`)

---

## 6. Migration Plan

1. **Preserve Research & Fix Flask ML Service (`backend/`)**:
   - Fix `model_loader.py` (`BASE_DIR` / dual-path discovery for `backend/data` and `data`, proper `MultimodalEmbeddingCache.load()`, remove broken dynamo import, support centralized/federated checkpoint loading).
   - Add local article image serving route (`/api/news/images/<news_id>.jpg`) and populate `image_url` in `/api/news/` and `/api/recommend/` responses when local thumbnail exists.
   - Improve recommendation fallback in `backend/routes/recommend.py` so when no `.pt` checkpoint is present, category-preference ranking runs transparently over the active catalogue (`mind` 100 articles or `demo`) with explicit `mode` metadata (`model` vs `category_fallback`).
   - Wire `privacy/` options cleanly into `federated/train.py` (controlled by `configs/privacy_config.yaml`) without weakening or breaking existing tests, and add `tests/test_privacy.py` and `tests/test_flask_api.py`.
2. **Spring Boot Application API (`spring-backend/`)**:
   - Java 21 + Maven + Spring Boot 3.x (`spring-boot-starter-web`, `spring-boot-starter-security`, `spring-boot-starter-data-mongodb`, `spring-boot-starter-validation`, `springdoc-openapi-starter-webmvc-ui`, JJWT, BCrypt).
   - Package layout: `com.example.newsrec.{config,security,auth,user,news,post,comment,like,follow,bookmark,feed,recommendation,notification,privacy,common}`.
   - Authentication: BCrypt + HTTP-only `SameSite=Lax` JWT cookie (plus Bearer header support for API clients) with server-side token revocation blocklist / expiry, CORS, and strict ownership enforcement.
   - MongoDB collections with indexes and cursor/page pagination: `users`, `posts`, `comments`, `likes`, `follows`, `bookmarks`, `notifications`, `reading_interactions`, `revoked_tokens`.
   - ML integration: `RestClient` / `WebClient` calling `ML_SERVICE_BASE_URL` with timeouts, pseudonymous `history` / `preferences` payload (zero PII/passwords/emails), circuit-safe fallback.
   - Image uploads: configurable Cloudinary or local upload storage (`UPLOAD_DIR`) with MIME/size validation.
3. **React + Vite + Tailwind Frontend (`frontend/`)**:
   - Archive/preserve legacy static dashboard reference or migrate cleanly into React + Vite + Tailwind + React Router + Axios + Lucide React. (Keep legacy research dashboard accessible or documented; replace `frontend/` with the Vite React app per target directory structure, preserving clean `package.json`, `.env.example`, and responsive desktop/tablet/mobile layouts).
4. **Documentation & Verification**:
   - `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/SECURITY_AND_PRIVACY.md`, `docs/SETUP.md`, `docker-compose.yml`, `.env.example` files, and full Maven + Vitest/Vite build + Pytest verification.

---

## 7. Risks & Compatibility Requirements

- **Python imports**: Root modules (`models`, `preprocessing`, `federated`, `privacy`, `evaluation`, `centralized`) must remain importable from repo root via `python -m ...` and `pytest`.
- **Flask endpoint compatibility**: Preserve `GET /api/health`, `POST /api/recommend/`, `GET /api/recommend/demo`, `GET /api/news/`, `GET /api/news/categories`, `GET /api/news/<id>`, and `GET /api/metrics/*`.
- **MongoDB availability**: Local `mongod` is installed (v8.2) though not running as a Windows service by default; setup docs and `docker-compose.yml` + Spring Boot tests must handle both local `mongod` and MongoDB Atlas cleanly, and Spring unit/MockMvc tests must run deterministically without requiring Atlas credentials.
- **Large artifacts / secrets**: Never commit `.pt` checkpoints, `data/`, `.env`, or credentials.

