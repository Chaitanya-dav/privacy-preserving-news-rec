"""Backend model loader — loads checkpoints, vocabularies, and embedding cache."""

import json
import logging
import os
from pathlib import Path
from typing import Any, Dict, Optional

import torch

logger = logging.getLogger(__name__)

_model = None
_model_checkpoint_name: Optional[str] = None
_embedding_cache = None
_parser = None          # MINDParser with vocabulary
_news_df = None         # news_parsed.tsv as DataFrame
_training_history: Dict[str, Any] = {}  # centralized + federated metric logs
_initialised = False

BASE_DIR = Path(__file__).resolve().parents[2]   # repository root
CHECKPOINT_DIR = BASE_DIR / "results" / "checkpoints"


def _resolve_data_subdir(subdir: str) -> Path:
    """Resolve data directory, checking root data/ first then backend/data/."""
    root_candidate = BASE_DIR / "data" / subdir
    backend_candidate = BASE_DIR / "backend" / "data" / subdir
    if root_candidate.exists() and any(root_candidate.iterdir()):
        return root_candidate
    if backend_candidate.exists():
        return backend_candidate
    return root_candidate


PROCESSED_DIR = _resolve_data_subdir("processed")
EMBEDDINGS_DIR = _resolve_data_subdir("embeddings")
RAW_IMAGES_DIR = _resolve_data_subdir("raw/images")


def get_images_dir() -> Path:
    """Return directory containing article thumbnail images."""
    return RAW_IMAGES_DIR


def _infer_user_pooling(state_dict: Dict[str, Any]) -> str:
    """Infer whether checkpoint uses attention or mean user pooling."""
    for key in state_dict.keys():
        if "user_encoder.attention" in key:
            return "attention"
    return "mean"


def _load_model(checkpoint_path: Path, device: torch.device):
    """Rebuild and load the recommender from a checkpoint .pt file."""
    import sys
    if str(BASE_DIR) not in sys.path:
        sys.path.insert(0, str(BASE_DIR))

    from models.recommender import MultimodalNewsRecommender

    state = torch.load(checkpoint_path, map_location=device, weights_only=False)
    if isinstance(state, dict) and "model_state_dict" in state:
        state = state["model_state_dict"]

    user_pooling = _infer_user_pooling(state)
    model = MultimodalNewsRecommender(
        text_input_dim=768,
        image_input_dim=512,
        fused_dim=256,
        fusion_type="concat_projection",
        user_pooling=user_pooling,
        scorer_type="dot",
    )
    model.load_state_dict(state, strict=False)
    model.to(device)
    model.eval()
    logger.info("Loaded model from %s (pooling=%s)", checkpoint_path, user_pooling)
    return model


def _load_embedding_cache(device: torch.device):
    from preprocessing.embedding_cache import MultimodalEmbeddingCache
    cache_path = EMBEDDINGS_DIR / "multimodal_embeddings.pt"
    if not cache_path.exists():
        logger.warning("Embedding cache not found at %s", cache_path)
        return None
    cache = MultimodalEmbeddingCache.load(cache_path)
    cache.device = device
    logger.info("Loaded embedding cache from %s", cache_path)
    return cache


def _load_parser():
    from preprocessing.mind_parser import MINDParser
    vocab_file = PROCESSED_DIR / "vocabularies.json"
    if not vocab_file.exists():
        logger.warning("Processed vocabularies not found at %s", vocab_file)
        return None
    parser = MINDParser(max_history_len=50)
    parser.load_processed(PROCESSED_DIR)
    logger.info("Loaded vocabulary: %d news, %d users", len(parser.news2idx), len(parser.user2idx))
    return parser


def _load_news_df():
    import pandas as pd
    tsv = PROCESSED_DIR / "news_parsed.tsv"
    if not tsv.exists():
        logger.warning("Parsed news TSV not found at %s", tsv)
        return None
    df = pd.read_csv(tsv, sep="\t", dtype=str).fillna("")
    df["news_idx"] = df["news_idx"].astype(int)
    return df


def _load_training_history() -> Dict[str, Any]:
    result: Dict[str, Any] = {}
    for name, fname in [
        ("centralized", "centralized_training_history.json"),
        ("federated",   "federated_training_history.json"),
    ]:
        path = CHECKPOINT_DIR / fname
        if path.exists():
            with open(path, encoding="utf-8") as f:
                result[name] = json.load(f)
    return result


def get_model():
    if not _initialised:
        _initialise()
    return _model


def get_embedding_cache():
    if not _initialised:
        _initialise()
    return _embedding_cache


def get_parser():
    if not _initialised:
        _initialise()
    return _parser


def get_news_df():
    if not _initialised:
        _initialise()
    return _news_df


def get_training_history():
    global _training_history
    if not _training_history:
        _training_history = _load_training_history()
    return _training_history


def get_model_status() -> Dict[str, Any]:
    if not _initialised:
        _initialise()
    return {
        "model_loaded": _model is not None,
        "cache_loaded": _embedding_cache is not None
        and _embedding_cache.text_embeddings is not None
        and _embedding_cache.image_embeddings is not None,
        "checkpoint": _model_checkpoint_name,
        "articles_count": len(_news_df) if _news_df is not None else 0,
    }


def _initialise():
    global _model, _model_checkpoint_name, _embedding_cache, _parser, _news_df, _training_history, _initialised
    _initialised = True
    device = torch.device("cpu")

    preference = os.environ.get("ML_MODEL_PREFERENCE", "federated").lower()
    if preference == "centralized":
        candidates = [
            "best_centralized_model.pt",
            "last_centralized_model.pt",
            "best_federated_model.pt",
            "last_federated_model.pt",
        ]
    else:
        candidates = [
            "best_federated_model.pt",
            "best_centralized_model.pt",
            "last_federated_model.pt",
            "last_centralized_model.pt",
        ]

    for ckpt in candidates:
        cp = CHECKPOINT_DIR / ckpt
        if cp.exists():
            try:
                _model = _load_model(cp, device)
                _model_checkpoint_name = ckpt
                break
            except Exception:
                logger.exception("Failed to load checkpoint %s", cp)

    _embedding_cache = _load_embedding_cache(device)
    _parser = _load_parser()
    _news_df = _load_news_df()
    _training_history = _load_training_history()
