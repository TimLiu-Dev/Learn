"""Three ways to see what quantization changed. Arrays are numpy arrays."""
import numpy as np


def log_softmax(logits):
    """Turn raw scores into log-probabilities. One row for each position in the text."""
    logits = logits - logits.max(axis=-1, keepdims=True)
    return logits - np.log(np.exp(logits).sum(axis=-1, keepdims=True))


def mean_kl(original, quantized):
    """Average KL divergence: how far the quantized model's probabilities are from the original's."""
    p, q = log_softmax(original), log_softmax(quantized)
    return float((np.exp(p) * (p - q)).sum(axis=-1).mean())


def same_first_choice(original, quantized):
    """Share of positions where both models put the same token first."""
    return float((original.argmax(axis=-1) == quantized.argmax(axis=-1)).mean())


def lost_and_gained(original_ok, quantized_ok):
    """Compare question by question: (only the original was right, only the quantized model was right)."""
    pairs = list(zip(original_ok, quantized_ok, strict=True))
    return sum(a and not b for a, b in pairs), sum(b and not a for a, b in pairs)
