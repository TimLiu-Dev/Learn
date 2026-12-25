"""Text to vectors, with a small open model that runs on your computer. The first call downloads it (about 70 MB)."""

from functools import cache

SIZE = 384


@cache
def _model():
    from fastembed import TextEmbedding

    return TextEmbedding("BAAI/bge-small-en-v1.5")


def embed_passages(texts: list[str]) -> list[list[float]]:
    return [vector.tolist() for vector in _model().passage_embed(texts)]


def embed_question(text: str) -> list[float]:
    return next(iter(_model().query_embed([text]))).tolist()
