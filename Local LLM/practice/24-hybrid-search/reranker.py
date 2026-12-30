"""A reranker reads the question and one passage together, and answers "yes" or "no". The score is the chance of "yes"."""
import mlx.core as mx
from mlx_lm import load

MODEL = "mlx-community/Qwen3-Reranker-0.6B-mxfp8"
TASK = "Given a web search query, retrieve relevant passages that answer the query"
# These texts come from the model page of Qwen3-Reranker. The model was trained with these words.
BEFORE = ('<|im_start|>system\nJudge whether the Document meets the requirements based on the Query and the Instruct provided. '
          'Note that the answer can only be "yes" or "no".<|im_end|>\n<|im_start|>user\n')
AFTER = "<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n"


class Reranker:
    def __init__(self):
        self.model, self.tokenizer = load(MODEL)
        self.yes = self.tokenizer.convert_tokens_to_ids("yes")
        self.no = self.tokenizer.convert_tokens_to_ids("no")

    def scores(self, query, texts):
        """One number from 0 to 1 for each text."""
        return [self._score(query, text) for text in texts]

    def _score(self, query, text):
        prompt = f"{BEFORE}<Instruct>: {TASK}\n<Query>: {query}\n<Document>: {text}{AFTER}"
        tokens = self.tokenizer.encode(prompt, add_special_tokens=False)
        logits = self.model(mx.array([tokens]))[0, -1]
        return mx.softmax(mx.stack([logits[self.yes], logits[self.no]]))[0].item()
