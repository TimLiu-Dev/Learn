(window.CARDS ??= {})["0018"] = [
  { q: "What does the Android Keystore protect?", a: "The key itself. It never enters your app's process, so nobody can copy it to another device. Code that runs as your app can still use it." },
  { q: "Why is a biometric check that only returns true weak?", a: "The answer is just an if in the app. Tie it to a key instead: the Keystore refuses to decrypt until the system has seen a real check." },
  { q: "Name five places where an app leaks data without wanting to.", a: "Logs, backups, screenshots in the app overview, the clipboard, notifications, caches of the web view or of the network library, and files on shared storage." },
  { q: "What must happen at logout?", a: "Delete tokens, keys, database, caches and scheduled jobs on the phone, and end the session on the server." },
  { q: "What replaced EncryptedSharedPreferences?", a: "It is deprecated. Google points to the platform APIs and the Android Keystore. For most data, private storage is enough. For tokens, encrypt with a Keystore key." }
];
