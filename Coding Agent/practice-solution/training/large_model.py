"""The fair comparison: a larger model that only gets the rules in the prompt. No training.

Run it in the normal course environment, because it uses practice/model.py:  python practice/training/large_model.py
"""

import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from finetune import LONG, read_queue
from model import MODEL, client, text_of
from support_messages import make_rows, test_sample


def ask(row: dict) -> bool:
    reply = client.messages.create(model=MODEL, max_tokens=2000, system=LONG, messages=[{"role": "user", "content": row["text"]}])
    return read_queue(text_of(reply)) == row["queue"]


rows = test_sample(make_rows())
with ThreadPoolExecutor(4) as pool:
    print(f"{MODEL}, prompt with rules: {sum(pool.map(ask, rows))} of {len(rows)} right")
