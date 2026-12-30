"""Create an API key.   python practice/45-gateway/new_key.py ipad

The key is printed once. Only its hash goes into config.toml.
"""
import hashlib
import secrets
import sys

name = sys.argv[1]
key = "sk-" + secrets.token_urlsafe(32)
print(f"Give this key to {name}. It is not stored anywhere:\n  {key}\n")
print(f'Add this to config.toml:\n[keys.{name}]\nsha256 = "{hashlib.sha256(key.encode()).hexdigest()}"')
print('models = ["main"]\nrequests_per_minute = 20\ntokens_per_minute = 60000')
