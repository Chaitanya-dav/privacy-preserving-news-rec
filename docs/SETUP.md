# Setup & Startup Guide

## Prerequisites

- **Python 3.10+** (with dependencies from `requirements.txt`)
- **Java 21 (JDK 21)** + **Maven 3.9+**
- **Node.js 20+ / 22+** and **npm**
- **MongoDB 7/8** (local `mongod` on port `27017` OR a MongoDB Atlas connection string)
- *(Optional)* **Docker & Docker Compose**

---

## 1. Environment Configuration

Copy the example environment templates (do not commit real `.env` files):

```powershell
Copy-Item backend\.env.example backend\.env
Copy-Item spring-backend\.env.example spring-backend\.env
Copy-Item frontend\.env.example frontend\.env
```

For **MongoDB Atlas**, set `MONGODB_URI` in `spring-backend/.env` (or environment variable):

```text
MONGODB_URI=mongodb+srv://<username>:<password>@<cluster-url>/newsrec_social?retryWrites=true&w=majority
```

Never embed real credentials in `application.yml` or source files.

---

## 2. Optional: Generate Embedding Cache & Trained ML Checkpoint

The repository includes 100 synthetic MIND news articles and images under `backend/data/`. Without `.pt` checkpoint files, Flask transparently serves `category_fallback` ranking over those 100 articles.

To generate `data/embeddings/multimodal_embeddings.pt` and train a live `MultimodalNewsRecommender` checkpoint (`results/checkpoints/best_federated_model.pt`):

```powershell
python -m preprocessing.pipeline --demo
python -m federated.train --rounds 3
```

---

## 3. Running Locally on Windows PowerShell

Open **4 terminals** (or run MongoDB as a background service):

### Terminal 1 — MongoDB (if using local MongoDB Server 8.2)
```powershell
New-Item -ItemType Directory -Force -Path "C:\data\db" | Out-Null
& "C:\Program Files\MongoDB\Server\8.2\bin\mongod.exe" --dbpath "C:\data\db"
```

### Terminal 2 — Python Flask ML Service (Port 5000)
```powershell
python -m backend.app
```

### Terminal 3 — Java Spring Boot API (Port 8080)
```powershell
Set-Location spring-backend
mvn spring-boot:run
```

### Terminal 4 — React + Vite Frontend (Port 5173)
```powershell
Set-Location frontend
npm install
npm run dev
```

Open `http://localhost:5173` in your browser. Swagger UI is at `http://localhost:8080/swagger-ui.html`.

---

## 4. Running via Docker Compose

```powershell
docker compose up --build
```

- Frontend: `http://localhost:3000`
- Spring Boot API: `http://localhost:8080`
- MongoDB: `localhost:27017`
- Flask ML Service: internal container network (`http://ml-service:5000`)

---

## 5. Verification Test Commands

```powershell
# 1. Python ML, privacy, and Flask API tests
python -m pytest tests/ -v

# 2. Spring Boot unit & security integration tests
Set-Location spring-backend
mvn test

# 3. Frontend production build
Set-Location frontend
npm run build
```

