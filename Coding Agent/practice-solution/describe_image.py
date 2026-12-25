"""Lesson 0024. Ask about a screenshot:  python practice/describe_image.py screenshot.png "Which button is cut off?"
Take one from the emulator:  adb exec-out screencap -p > screenshot.png
The model must accept images. Check this in the model's description."""

import base64
import sys
from pathlib import Path

from model import MODEL, client, text_of

if len(sys.argv) < 2:
    sys.exit(__doc__)
file = Path(sys.argv[1])
kind = {".png": "image/png", ".jpg": "image/jpeg", ".jpeg": "image/jpeg", ".webp": "image/webp"}[file.suffix.lower()]
question = " ".join(sys.argv[2:]) or "List every visible text of this screen. Write 'unreadable' where you are not sure."
reply = client.messages.create(model=MODEL, max_tokens=4000, messages=[{"role": "user", "content": [
    {"type": "image", "source": {"type": "base64", "media_type": kind, "data": base64.b64encode(file.read_bytes()).decode()}},
    {"type": "text", "text": question},
]}])
print(text_of(reply))
print(f"[{reply.usage.input_tokens} tokens in]")
