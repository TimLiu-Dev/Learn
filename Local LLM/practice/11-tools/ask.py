"""Ask a question about the notes. The model decides which files it reads.

    python ask.py "When does release 4.2 go to all users, and who signs it?"
    ANSWER=solution python ask.py "..."       with the finished tools
"""
import os
import sys
from functools import partial
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE / os.environ.get("ANSWER", "")), str(HERE.parent)]
from file_tools import file_tools
from llm import chat
from toolkit import answer

question = sys.argv[1] if len(sys.argv) > 1 else "When does release 4.2 go to all users, and who signs it?"
text, messages = answer(question, file_tools(HERE / "notes"), partial(chat, max_tokens=4000))
for message in messages[2:-1]:
    for call in message.get("tool_calls", []):
        print(f"call    {call['function']['name']}({call['function']['arguments']})")
    if message["role"] == "tool":
        print(f"result  {message['content'][:90]!r}")
print(f"\n{text}")
