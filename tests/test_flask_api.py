"""Integration tests for Flask ML Service API compatibility."""

import pytest
from backend.app import create_app


@pytest.fixture(scope="module")
def client():
    app = create_app()
    app.config["TESTING"] = True
    with app.test_client() as c:
        yield c


def test_health_endpoint(client):
    res = client.get("/api/health")
    assert res.status_code == 200
    body = res.get_json()
    assert body["status"] == "ok"
    assert body["service"] == "news-rec-api"
    assert "model_loaded" in body


def test_news_catalogue_and_categories(client):
    res = client.get("/api/news/?page=1&per_page=5")
    assert res.status_code == 200
    body = res.get_json()
    assert body["total"] >= 1
    assert len(body["articles"]) <= 5

    cats = client.get("/api/news/categories")
    assert cats.status_code == 200
    assert len(cats.get_json()["categories"]) >= 1


def test_single_article_and_thumbnail(client):
    res = client.get("/api/news/?page=1&per_page=1")
    first = res.get_json()["articles"][0]
    detail = client.get(f"/api/news/{first['news_id']}")
    assert detail.status_code == 200
    assert detail.get_json()["news_id"] == first["news_id"]

    if first.get("image_url", "").startswith("/api/news/images/"):
        img = client.get(first["image_url"])
        assert img.status_code == 200


def test_recommend_endpoints_contract(client):
    demo = client.get("/api/recommend/demo")
    assert demo.status_code == 200
    assert "recommendations" in demo.get_json()

    post_res = client.post(
        "/api/recommend/",
        json={"history": ["N00001"], "preferred_categories": ["technology"], "top_k": 5},
    )
    assert post_res.status_code == 200
    payload = post_res.get_json()
    assert payload["mode"] in ("model", "category_fallback", "demo_category_fallback")
    assert len(payload["recommendations"]) <= 5

    bad_res = client.post("/api/recommend/", json={"history": "not-a-list"})
    assert bad_res.status_code == 400


def test_metrics_summary_endpoint(client):
    res = client.get("/api/metrics/summary")
    assert res.status_code == 200
    body = res.get_json()
    assert "centralized" in body or "federated" in body

