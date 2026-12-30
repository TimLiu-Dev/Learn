"""Three ways to see what quantization changed. Arrays are numpy arrays."""
import numpy as np


def log_softmax(logits):
    """Turn raw scores into log-probabilities. One row for each position in the text."""
    logits = logits - logits.max(axis=-1, keepdims=True)
    return logits - np.log(np.exp(logits).sum(axis=-1, keepdims=True))


def mean_kl(original, quantized):
    """Average KL divergence: how far the quantized model's probabilities are from the original's.

    For one position: the sum over all tokens of p * (log p - log q).
    p comes from the original model, q from the quantized one. Then take the mean over the positions.
    """
    raise NotImplementedError("mean_kl")


def same_first_choice(original, quantized):
    """Share of positions (0 to 1) where both models put the same token first."""
    raise NotImplementedError("same_first_choice")


def lost_and_gained(original_ok, quantized_ok):
    """Compare question by question. Both arguments are lists of True and False.

    Return (questions that only the original got right, questions that only the quantized model got right).
    """
    raise NotImplementedError("lost_and_gained")
