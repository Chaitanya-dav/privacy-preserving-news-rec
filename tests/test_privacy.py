"""Unit tests for Privacy Mechanisms (Differential Privacy & Secure Aggregation)
and Flask ML Service API compatibility.
"""

import numpy as np
import pytest

from privacy.differential_privacy import (
    DifferentialPrivacyModule,
    add_gaussian_noise,
    clip_parameter_update,
)
from privacy.secure_aggregation import (
    PairwiseMaskingSecAgg,
    ShamirSecretSharing,
)


def test_clip_parameter_update_bounds_l2_norm():
    params = [np.array([3.0, 4.0], dtype=np.float32)]  # L2 norm = 5.0
    clipped, raw_norm = clip_parameter_update(params, clip_norm=2.5)
    assert pytest.approx(raw_norm, rel=1e-5) == 5.0
    clipped_norm = float(np.sqrt(np.sum(clipped[0] ** 2)))
    assert pytest.approx(clipped_norm, rel=1e-5) == 2.5


def test_differential_privacy_module_adds_noise_and_estimates_epsilon():
    dp = DifferentialPrivacyModule(clip_norm=1.0, noise_multiplier=0.1, target_delta=1e-5)
    updates = [
        ([np.ones((4, 4), dtype=np.float32)], 10),
        ([np.ones((4, 4), dtype=np.float32) * 2.0], 20),
    ]
    noisy = dp.apply_dp_to_client_updates(updates, seed=42)
    assert len(noisy) == 2
    assert noisy[0][1] == 10
    assert not np.allclose(noisy[0][0][0], updates[0][0][0])

    eps = dp.estimate_cumulative_epsilon(rounds=5, subsampling_ratio=1.0)
    assert eps > 0.0 and np.isfinite(eps)


def test_pairwise_masking_secagg_cancels_to_zero():
    c0 = [np.array([[1.0, 2.0], [3.0, 4.0]], dtype=np.float32)]
    c1 = [np.array([[5.0, 6.0], [7.0, 8.0]], dtype=np.float32)]
    c2 = [np.array([[-2.0, 1.0], [0.5, -1.5]], dtype=np.float32)]
    updates = [(c0, 10), (c1, 15), (c2, 20)]

    secagg = PairwiseMaskingSecAgg(round_num=3)
    masked = secagg.mask_client_updates(updates)

    # Individual masked vectors differ from raw updates
    assert not np.allclose(masked[0][0][0], c0[0])

    # Algebraic sum of masked vectors equals algebraic sum of raw vectors
    raw_sum = c0[0] + c1[0] + c2[0]
    masked_sum = masked[0][0][0] + masked[1][0][0] + masked[2][0][0]
    np.testing.assert_allclose(masked_sum, raw_sum, atol=1e-4)


def test_shamir_secret_sharing_reconstructs_from_k_shares():
    sss = ShamirSecretSharing(threshold_k=3, total_n=5, prime=104729)
    secret = 42424
    shares = sss.split_secret(secret)
    assert len(shares) == 5

    # Reconstruct from any 3 shares
    assert sss.reconstruct_secret([shares[0], shares[2], shares[4]]) == secret
    assert sss.reconstruct_secret([shares[1], shares[3], shares[4]]) == secret

    with pytest.raises(ValueError):
        sss.reconstruct_secret(shares[:2])

