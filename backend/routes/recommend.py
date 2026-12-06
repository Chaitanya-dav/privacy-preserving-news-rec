"""Recommendation routes — neural model inference with transparent fallback."""

import logging
from typing import List, Optional
from flask import Blueprint, jsonify, request

from backend.routes.news import get_catalogue
from backend.services.demo_news import DEMO_NEWS

logger = logging.getLogger(__name__)
recommend_bp = Blueprint("recommend", __name__)


def category_fallback_recommendations(
    history: List[str],
    preferred_categories: Optional[List[str]] = None,
    top_k: int = 10,
):
    """Transparent category-preference fallback when neural checkpoints are unavailable."""
    articles, source = get_catalogue()
    if not articles:
        articles, source = DEMO_NEWS, "demo"

    history_ids = {
        str(item.get("news_id", "")) if isinstance(item, dict) else str(item)
        for item in history
    }

    categories = {}
    for cat in (preferred_categories or []):
        if isinstance(cat, str) and cat.strip():
            key = cat.strip().lower()
            categories[key] = categories.get(key, 0) + 2

    for article in articles:
        if article["news_id"] in history_ids:
            category = str(article.get("category", "")).lower()
            if category:
                categories[category] = categories.get(category, 0) + 3

    candidates = [
        article for article in articles
        if article["news_id"] not in history_ids
    ]

    candidates.sort(
        key=lambda article: (
            -categories.get(str(article.get("category", "")).lower(), 0),
            article["news_id"],
        )
    )

    mode = "category_fallback" if source == "mind" else "demo_category_fallback"
    recommendations = []
    for rank, article in enumerate(candidates[:top_k], start=1):
        result = dict(article)
        result["rank"] = rank
        result["score"] = float(categories.get(str(article.get("category", "")).lower(), 0))
        result["recommendation_mode"] = mode
        recommendations.append(result)

    return recommendations, mode


@recommend_bp.route("/", methods=["POST"])
def recommend():
    data = request.get_json(silent=True) or {}
    history = data.get("history", [])
    preferred_categories = data.get("preferred_categories", [])
    candidates = data.get("candidates")
    top_k = data.get("top_k", 10)

    if not isinstance(history, list):
        return jsonify({
            "error": "history must be a list of article IDs"
        }), 400

    if preferred_categories is not None and not isinstance(preferred_categories, list):
        return jsonify({
            "error": "preferred_categories must be a list of strings"
        }), 400

    if candidates is not None and not isinstance(candidates, list):
        return jsonify({
            "error": "candidates must be a list of article IDs"
        }), 400

    try:
        top_k = min(50, max(1, int(top_k)))
    except (TypeError, ValueError):
        top_k = 10

    # Try trained multimodal recommender first
    try:
        from backend.services.recommender_service import get_top_k_recommendations

        results = get_top_k_recommendations(
            history_news_ids=[str(h) for h in history],
            candidate_news_ids=[str(c) for c in candidates] if candidates else None,
            top_k=top_k,
        )

        if results:
            return jsonify({
                "mode": "model",
                "recommendations": results,
            })
    except Exception:
        logger.exception("Existing model unavailable; using category fallback recommendations.")

    recs, mode = category_fallback_recommendations(
        history=[str(h) for h in history],
        preferred_categories=preferred_categories,
        top_k=top_k,
    )
    return jsonify({
        "mode": mode,
        "notice": (
            "Trained model checkpoint or embedding cache is not loaded; "
            "using transparent category-preference fallback."
        ),
        "recommendations": recs,
    })


@recommend_bp.route("/demo", methods=["GET"])
def recommend_demo():
    articles, source = get_catalogue()
    seed = [articles[0]["news_id"], articles[1]["news_id"]] if len(articles) >= 2 else ["DEMO001", "DEMO005"]
    recs, mode = category_fallback_recommendations(seed, top_k=10)

    return jsonify({
        "mode": mode,
        "source": source,
        "history_seed": seed,
        "recommendations": recs,
    })
