(window.CARDS ??= {})["0004"] = [
  { q: "Hashing, encryption, signature: which one can be undone, and by whom?", a: "Only encryption, by whoever has the key. A hash cannot be turned back. A signature hides nothing: it proves who wrote the data and that it was not changed." },
  { q: "Why is SHA-256 wrong for passwords?", a: "It is very fast, so an attacker with a stolen database can try huge numbers of guesses. Use a slow function made for passwords: Argon2id, scrypt or bcrypt, with a different salt for each user." },
  { q: "What does AES-GCM give you that plain AES modes do not?", a: "It also detects changes. Decryption fails if one bit of the data was altered. This is called authenticated encryption." },
  { q: "What must never happen with a GCM nonce (IV)?", a: "It must never be used twice with the same key. Create a new random one for each message and store it next to the data. It is not secret." },
  { q: "Which random generator do you use for tokens and keys?", a: "java.security.SecureRandom. java.util.Random can be predicted from a few outputs." },
  { q: "Where must a key not be?", a: "In the source code, in the app, or next to the data it protects. On a server use a key service, on Android the Keystore." }
];
