(window.CARDS ??= {})["0007"] = [
  { q: "OAuth 2.0 and OpenID Connect: what is each one for?", a: "OAuth gives an app limited access to an API (access token). OpenID Connect adds login: it tells the app who the user is (ID token)." },
  { q: "What does PKCE prevent, and how?", a: "A stolen authorization code is useless. The app sends the hash of a secret first, and must show the secret itself when it exchanges the code." },
  { q: "Why may a mobile app have no client secret?", a: "Everyone can take it out of the APK. A mobile app is a public client, so it uses PKCE instead." },
  { q: "What must a server check on every JWT?", a: "Signature with a fixed algorithm and a known key, issuer, audience, expiry, and the type of the token. Then authorization for the object." },
  { q: "What is refresh token rotation?", a: "Each refresh token works once and is replaced by a new one. If an old one appears again, somebody has a copy, and the whole family is ended." },
  { q: "Why do passkeys resist phishing?", a: "Each one is bound to a domain, and the browser or phone checks the domain. The server stores only a public key, so a leak of the database reveals no secret." }
];
