# Privacy-Preserving Multimodal News Recommendation Social Platform

A responsive, full-stack **social-news web application** powered by **React + Vite + Tailwind CSS**, **Java Spring Boot + MongoDB**, and the preserved **Python Flask + PyTorch + Flower** multimodal news recommendation and federated-learning research pipeline.

## Architecture

- **Frontend (`frontend/`)**: React 18, Vite, Tailwind CSS, React Router, Axios, Lucide icons. Adaptive desktop 3-column layout, tablet layout, and mobile top-bar + bottom-nav experience.
- **Application Backend (`spring-backend/`)**: Java 21, Spring Boot 3.4, Spring Security (BCrypt + HTTP-only JWT cookies + logout revocation), Spring Data MongoDB, Bean Validation, OpenAPI/Swagger UI, and `RestClient` integration with the internal Flask ML service.
- **ML & Research Service (`backend/`, `models/`, `preprocessing/`, `centralized/`, `federated/`, `privacy/`, `evaluation/`)**: Preserved PyTorch `MultimodalNewsRecommender`, MIND dataset parser, multimodal feature extractors, Flower FedAvg simulation, and DP/SecAgg research modules.

## Documentation

- [Repository Audit & Baseline](docs/REPOSITORY_AUDIT.md)
- [System Architecture](docs/ARCHITECTURE.md)
- [API Reference](docs/API.md)
- [Security & Privacy Architecture](docs/SECURITY_AND_PRIVACY.md)
- [Setup & Startup Guide](docs/SETUP.md)

## Quick Start (Local Development)

1. Start MongoDB (`27017`) and the Python Flask ML service (`python -m backend.app` on port `5000`).
2. Start Spring Boot (`cd spring-backend && mvn spring-boot:run` on port `8080`).
3. Start React (`cd frontend && npm install && npm run dev` on port `5173`).

See [docs/SETUP.md](docs/SETUP.md) for Windows PowerShell commands, Docker Compose (`docker compose up --build`), and MongoDB Atlas instructions.
