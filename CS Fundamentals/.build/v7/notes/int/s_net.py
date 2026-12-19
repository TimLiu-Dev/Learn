from lib import *
core=[
sec('Beyond request/response (L31)',[
 ('Pick','rare updates → poll · server push → SSE · chatty both ways → WebSocket'),
 ('Long polling','request hangs until there’s news, then re-request'),
 ('SSE','<code>text/event-stream</code>; <code>event:</code> <code>data:</code> <code>id:</code> <code>retry:</code> lines; blank line ends an event ★'),
 ('SSE reconnect','browser resends <code>Last-Event-ID</code>; server resumes after it'),
 ('WebSocket','<code>Upgrade: websocket</code> + <code>Sec-WebSocket-Key</code> → <code>101</code>'),
 ('Accept','base64(SHA-1(key + fixed GUID)): proves the server speaks WebSocket'),
],L(31)+' · <a href="https://html.spec.whatwg.org/multipage/server-sent-events.html">HTML: SSE</a> · <a href="https://www.rfc-editor.org/rfc/rfc6455">RFC 6455</a>'),
sec('API styles, webhooks &amp; attacks (L32, L33)',[
 ('REST','resources + HTTP caching; public APIs'),
 ('gRPC','protobuf over HTTP/2, generated stubs, streaming; service to service'),
 ('GraphQL','client picks fields: no over-/under-fetching; caching and cost harder'),
 ('Webhook','provider POSTs events to you, at least once → dedupe by event id ★; 2xx fast, work later'),
 ('Signature','HMAC-SHA256 over timestamp + raw body; <code>MessageDigest.isEqual</code>; reject old'),
 ('SSRF ★','server fetches a user URL → internal hosts, 169.254.169.254: allowlist, block private IPs'),
 ('Deserialization ★','never <code>ObjectInputStream</code> on untrusted bytes; JSON into explicit DTOs'),
 ('Cert lifetimes','max 200 days (2026) → 100 (2027) → 47 (2029): automate with ACME'),
],L(32)+' · '+L(33)+' · <a href="https://cheatsheetseries.owasp.org/cheatsheets/Server_Side_Request_Forgery_Prevention_Cheat_Sheet.html">OWASP SSRF</a> · <a href="https://cabforum.org/working-groups/server/baseline-requirements/">CA/B Forum BR</a>'),
sec('Token keys &amp; second factors (L55)',[
 ('JWKS','issuer publishes public keys at <code>jwks_uri</code>; pick by <code>kid</code>; refetch on unknown kid (rate-limited)'),
 ('Alg confusion ★','pin the algorithm per key; never trust the header’s <code>alg</code>'),
 ('TOTP','HMAC(secret, ⌊unix / 30⌋) → 6 digits; accept ±1 step (RFC 6238)'),
 ('Passkeys','WebAuthn key pair per site; signs a challenge; bound to the RP ID → phishing-resistant'),
 ('OAuth 2.1','still an IETF draft: 2.0 + PKCE always, no implicit or password grant'),
],L(55)+' · <a href="https://www.rfc-editor.org/rfc/rfc7517">RFC 7517</a> · <a href="https://www.rfc-editor.org/rfc/rfc6238">RFC 6238</a> · <a href="https://www.w3.org/TR/webauthn-3/">WebAuthn</a>'),
]
elect=[
sec('TCP in depth (%s)'%E(13),[
 ('In flight','min(cwnd, rwnd) unacknowledged bytes'),
 ('Slow start','cwnd doubles per RTT up to ssthresh; then AIMD'),
 ('On loss','Reno × 0.5 · CUBIC × 0.7 (β), then regrow'),
 ('Nagle ★','write-write-read + delayed ACK → ~40 ms stalls: one write, or <code>setTcpNoDelay(true)</code>'),
 ('HoL blocking','HTTP/2: one lost packet stalls every stream · QUIC: only its own'),
],'<a href="https://www.rfc-editor.org/rfc/rfc5681">RFC 5681</a> · <a href="https://www.rfc-editor.org/rfc/rfc9438">RFC 9438</a> · <a href="https://www.rfc-editor.org/rfc/rfc9000">RFC 9000</a>'),
sec('RPC beyond REST (%s)'%E(14),[
 ('Protobuf key','(field number &lt;&lt; 3) | wire type: 0 varint · 1 i64 · 2 LEN · 5 i32'),
 ('Varint','7 bits per byte, top bit = more; <code>sint</code> = ZigZag <code>(n &lt;&lt; 1) ^ (n &gt;&gt; 31)</code>'),
 ('Evolve ★','never reuse a field number: <code>reserved 3;</code>'),
 ('Deadlines','set on every call; sent as <code>grpc-timeout</code>; pass the remainder on'),
 ('Retry','only <code>UNAVAILABLE</code> by default, with backoff'),
 ('GraphQL N+1','resolver per item → DataLoader batches keys; limit depth/cost'),
],'<a href="https://protobuf.dev/programming-guides/encoding/">Protobuf encoding</a> · <a href="https://grpc.io/docs/guides/deadlines/">gRPC deadlines</a> · <a href="https://github.com/graphql/dataloader">DataLoader</a>'),
sec('Applied cryptography (%s)'%E(15),[
 ('TLS 1.3','1 RTT: key shares → Certificate + CertificateVerify + Finished; ephemeral keys = forward secrecy'),
 ('Validate','chain to a trust anchor → dates → hostname; never a trust-all manager ★'),
 ('AES-GCM','<code>AES/GCM/NoPadding</code>, 12-byte nonce, never reused with a key ★'),
 ('<code>getInstance("AES")</code> ★','= ECB: equal blocks → equal ciphertext'),
 ('Envelope','data under a DEK; DEK wrapped by a KEK; rotate KEK = re-wrap, not re-encrypt'),
 ('Post-quantum','hybrid X25519 + ML-KEM key exchange: JDK 27 default (JEP 527); harvest-now-decrypt-later'),
],E(15)+' · <a href="https://openjdk.org/jeps/527">JEP 527</a> · <a href="https://cheatsheetseries.owasp.org/cheatsheets/Cryptographic_Storage_Cheat_Sheet.html">OWASP crypto storage</a>'),
]
apply('networks-and-web.html',core,elect,kicker_add=', plus electives '+E(13)+', '+E(14)+', '+E(15))
