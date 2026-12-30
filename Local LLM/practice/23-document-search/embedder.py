"""Turn texts into vectors: a list of float lists, each with length 1.

    Embedder()                      EmbeddingGemma 2, in this Python program
    Embedder(model="qwen3")         Qwen3-Embedding 0.6B, to compare
    Embedder(server_model="NAME")   asks your model server through practice/llm.py, with the prefixes of `model`
"""
import math
import sys
from pathlib import Path

# name: (repository, text before a document, text before a question). The texts come from the model pages.
MODELS = {
    "gemma": ("mlx-community/embeddinggemma-2-8bit", "title: none | text: ", "task: search result | query: "),
    "qwen3": ("mlx-community/Qwen3-Embedding-0.6B-8bit", "",
              "Instruct: Given a web search query, retrieve relevant passages that answer the query\nQuery:"),
}


class Embedder:
    def __init__(self, dims=512, model="gemma", server_model=None):
        self.dims = dims
        self.server_model = server_model
        repository, self.before_document, self.before_query = MODELS[model]
        if not server_model:
            from mlx_vlm.embedding_loader import load_embedding_model
            from mlx_vlm.utils import get_model_path
            from transformers import AutoTokenizer
            path = get_model_path(repository)
            self.model, self.tokenizer = load_embedding_model(path), AutoTokenizer.from_pretrained(path)

    def documents(self, texts):
        return self._embed([self.before_document + text for text in texts])

    def query(self, text):
        return self._embed([self.before_query + text])[0]

    def _embed(self, texts):
        vectors = self._ask_server(texts) if self.server_model else self._run_here(texts)
        return [normalize(vector[: self.dims]) for vector in vectors]

    def _run_here(self, texts, batch=16):
        import mlx.core as mx
        vectors = []
        for start in range(0, len(texts), batch):
            inputs = self.tokenizer(texts[start:start + batch], padding=True, truncation=True, max_length=2048, return_tensors="np")
            output = self.model(**{key: mx.array(value) for key, value in inputs.items()})
            vectors += output.text_embeds.astype(mx.float32).tolist()
        return vectors

    def _ask_server(self, texts):
        sys.path.append(str(Path(__file__).resolve().parents[1]))
        from llm import embed
        return embed(texts, self.server_model)


def normalize(vector):
    length = math.sqrt(sum(x * x for x in vector)) or 1.0
    return [x / length for x in vector]
