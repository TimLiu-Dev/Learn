"""Real constrained decoding with a small model, without a server.

    pip install -r requirements-constrained.txt
    python constrained.py

The class Mask runs after every step of the model. It sets the score of all forbidden tokens to minus infinity.
"""
import json

import mlx.core as mx
import numpy as np
import xgrammar as xgr
from jsonschema import validate
from mlx_lm import generate, load
from mlx_lm.sample_utils import make_sampler

MODEL = "mlx-community/Qwen3-0.6B-4bit"
SCHEMA = {
    "type": "object",
    "properties": {
        "title": {"type": "string", "maxLength": 30},
        "minutes": {"type": "integer", "minimum": 1, "maximum": 60},
        "level": {"type": "string", "enum": ["easy", "medium", "hard"]},
    },
    "required": ["title", "minutes", "level"],
    "additionalProperties": False,
}
TEXTS = [
    "Rewrite the payment documentation, about three hours, very hard.",
    "Fix a typo on the login page, five minutes.",
    "Upgrade Gradle, half an hour, not difficult.",
    "Call the bank about the certificate.",
    "Move the database to a new server, takes all night, risky.",
    "Add a dark theme. Maybe 45 minutes.",
    "Remove one unused import. 1 minute.",
    "Write tests for the sync worker, 90 minutes, quite hard.",
    "Change the app icon, 10 min",
    "Plan the release party",
]

model, tokenizer = load(MODEL)
info = xgr.TokenizerInfo.from_huggingface(tokenizer._tokenizer, vocab_size=model.args.vocab_size)
grammar = xgr.GrammarCompiler(info).compile_json_schema(json.dumps(SCHEMA))


class Mask:
    def __init__(self):
        self.matcher = xgr.GrammarMatcher(grammar)
        self.started = False

    def __call__(self, tokens, logits):
        if self.started:
            self.matcher.accept_token(int(tokens[-1]))  # the token that was chosen in the last step
        self.started = True
        if self.matcher.is_terminated():
            return logits
        bits = xgr.allocate_token_bitmask(1, info.vocab_size)
        self.matcher.fill_next_token_bitmask(bits)
        allowed = np.unpackbits(bits.numpy().view(np.uint8), bitorder="little")[: logits.shape[-1]].astype(bool)
        return mx.where(mx.array(allowed), logits, -mx.inf)


def run(constrained):
    valid = 0
    print(f"\n{'WITH' if constrained else 'WITHOUT'} the token mask")
    for text in TEXTS:
        prompt = f"Return a task as JSON that matches this schema:\n{json.dumps(SCHEMA)}\nOnly JSON.\nText: {text}"
        prompt = tokenizer.apply_chat_template([{"role": "user", "content": prompt}], add_generation_prompt=True, enable_thinking=False)
        answer = generate(model, tokenizer, prompt, max_tokens=80, sampler=make_sampler(0.7), logits_processors=[Mask()] if constrained else None)
        body = answer.strip().removeprefix("```json").removesuffix("```")  # be fair: a fence is easy to remove
        try:
            validate(json.loads(body), SCHEMA)
            ok = True
        except Exception:
            ok = False
        valid += ok
        print(f"  {'valid  ' if ok else 'INVALID'} {text}\n          {' '.join(body.split())}")
    print(f"  {valid} of {len(TEXTS)} valid")


mx.random.seed(1)
run(False)
run(True)
