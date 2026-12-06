"""Recommendation service — scores candidates for a given user history."""

import logging
from typing import List, Optional

import torch

logger = logging.getLogger(__name__)


def get_top_k_recommendations(
    history_news_ids: List[str],
    candidate_news_ids: Optional[List[str]],
    top_k: int = 10,
) -> List[dict]:
    """Return top-K recommendations ranked by click score from the trained model.

    Returns an empty list if the trained model or embedding cache is unavailable,
    so callers can transparently fall back to category/popularity ranking.
    """
    from backend.services.model_loader import (
        get_model,
        get_embedding_cache,
        get_parser,
        get_news_df,
        get_images_dir,
        get_model_status,
    )

    model = get_model()
    cache = get_embedding_cache()
    parser = get_parser()
    news_df = get_news_df()

    if model is None or cache is None or cache.text_embeddings is None or parser is None:
        logger.warning("Model or embedding cache not loaded — cannot run neural inference.")
        return []

    history_indices = [parser.news2idx.get(str(nid), 0) for nid in history_news_ids[-50:]]
    max_h = parser.max_history_len
    if len(history_indices) < max_h:
        history_indices = [0] * (max_h - len(history_indices)) + history_indices
    else:
        history_indices = history_indices[-max_h:]

    history_set = set(str(nid) for nid in history_news_ids)

    if not candidate_news_ids:
        candidate_news_ids = [
            nid for nid in parser.news2idx
            if nid not in ("<PAD>",) and nid not in history_set
        ]

    candidate_indices = [parser.news2idx.get(str(nid), 0) for nid in candidate_news_ids]
    valid = [(nid, idx) for nid, idx in zip(candidate_news_ids, candidate_indices) if idx != 0]
    if not valid:
        return []
    valid_nids, valid_idxs = zip(*valid)

    with torch.no_grad():
        hist_t = torch.tensor([history_indices], dtype=torch.long)
        cand_t = torch.tensor([list(valid_idxs)], dtype=torch.long)
        scores = model.session_forward(cand_t, hist_t, cache)
        scores = scores[0].cpu().tolist()

    ranked = sorted(zip(valid_nids, scores), key=lambda x: -x[1])[:top_k]

    news_map = {}
    if news_df is not None:
        news_map = news_df.set_index("news_id")[
            ["title", "category", "subcategory", "abstract", "url"]
        ].to_dict("index")

    images_dir = get_images_dir()
    status = get_model_status()
    ckpt_label = status.get("checkpoint") or "model"

    results = []
    for rank, (nid, score) in enumerate(ranked, 1):
        meta = news_map.get(nid, {})
        image_url = ""
        if (images_dir / f"{nid}.jpg").exists():
            image_url = f"/api/news/images/{nid}.jpg"

        results.append({
            "rank": rank,
            "news_id": nid,
            "title": meta.get("title", nid),
            "category": meta.get("category", ""),
            "subcategory": meta.get("subcategory", ""),
            "abstract": meta.get("abstract", "")[:240],
            "url": meta.get("url", ""),
            "image_url": image_url,
            "source": "MIND dataset",
            "score": round(float(score), 6),
            "recommendation_mode": "model",
            "checkpoint": ckpt_label,
        })

    return results
