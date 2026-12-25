"""Lesson 0003. How many tokens does the same idea cost?  python practice/tokens.py
Guess first, then run it. Add your own language and a file of your own app."""

from model import MODEL, client

SAMPLES = {
    "English": "The user must sign in again after seven days without activity.",
    "German": "Nach sieben Tagen ohne Aktivität muss sich der Benutzer erneut anmelden.",
    "Chinese": "用户七天没有活动后必须重新登录。",
    "Kotlin": "if (now - lastActive > 7.days) { sessionStore.clear(); navigator.goTo(Screen.SignIn) }",
    "JSON": '{"rule": {"inactiveDays": 7, "action": "SIGN_IN_AGAIN", "enabled": true}}',
    "UUIDs": "7f3c1a9e-52d4-4b8f-9c06-e1ab37d5f240 c0d94e17-8a6b-4f52-b3e9-5d2710fa68cb",
}


def count(text: str) -> int:
    """Input tokens that the server reports for this text, including the small frame around a message."""
    reply = client.messages.create(model=MODEL, max_tokens=1, messages=[{"role": "user", "content": text}])
    return reply.usage.input_tokens


frame = count("a") - 1
for name, text in SAMPLES.items():
    tokens = count(text) - frame
    print(f"{name:8} {len(text):4} characters {tokens:4} tokens  {len(text) / tokens:.1f} characters per token")
