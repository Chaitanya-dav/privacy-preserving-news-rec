FROM python:3.11-slim

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY backend/ ./backend/
COPY models/ ./models/
COPY preprocessing/ ./preprocessing/
COPY evaluation/ ./evaluation/
COPY federated/ ./federated/
COPY privacy/ ./privacy/
COPY centralized/ ./centralized/
COPY configs/ ./configs/
COPY results/ ./results/
COPY wsgi.py .

EXPOSE 5000
CMD ["python", "-m", "backend.app"]

