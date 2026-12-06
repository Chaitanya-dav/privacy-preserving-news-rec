"""Privacy-Preserving Multimodal News Recommender — Flask ML Service.

Serves live recommendations from trained centralized/federated checkpoints,
training metrics, and the MIND news catalogue via an internal JSON REST API.
"""

import logging
import os

from flask import Flask, jsonify
from flask_cors import CORS

from backend.routes.metrics import metrics_bp
from backend.routes.news import news_bp
from backend.routes.recommend import recommend_bp

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(name)s — %(message)s",
)
logger = logging.getLogger(__name__)


def create_app() -> Flask:
    """Application factory."""
    app = Flask(__name__)
    allowed_origins = os.environ.get("FLASK_CORS_ORIGINS", "http://localhost:8080,http://localhost:5173").split(",")
    CORS(app, origins=[o.strip() for o in allowed_origins if o.strip()])

    app.register_blueprint(recommend_bp, url_prefix="/api/recommend")
    app.register_blueprint(metrics_bp, url_prefix="/api/metrics")
    app.register_blueprint(news_bp, url_prefix="/api/news")

    @app.route("/api/health")
    def health():
        from backend.services.model_loader import get_model_status
        status = get_model_status()
        return jsonify({
            "status": "ok",
            "service": "news-rec-api",
            **status,
        })

    @app.errorhandler(404)
    def not_found(e):
        return jsonify({"error": "Not found", "code": 404}), 404

    @app.errorhandler(500)
    def internal_error(e):
        return jsonify({"error": "Internal server error", "code": 500}), 500

    logger.info("Flask app created — blueprints: recommend, metrics, news.")
    return app


if __name__ == "__main__":
    port = int(os.environ.get("PORT", 5000))
    debug = os.environ.get("FLASK_DEBUG", "false").lower() == "true"
    app = create_app()
    app.run(host="0.0.0.0", port=port, debug=debug)
