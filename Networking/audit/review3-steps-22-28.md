# Review 3: Steps 22–28 (independent review)

Reviewer scope: Steps 22–28 under the brief's rule "Step N = line N of `scripts/lesson-order.txt`, ignoring `#` lines". That gives `0022-dns-in-practice.html` through `0028-http3-and-quic.html`. Each file's own header confirms it ("Step 22" … "Step 28").

**Note on scope:** read literally, physical lines 22–28 of the file would be 0021–0027, because line 1 is a comment. I followed the brief's definition. Step 21 (`0021-dns-architecture.html`) belongs to the previous range and was not reviewed here.

Date of checks: 2026-12-22, on macOS (Apple Silicon), with JDK 25 at `/opt/homebrew/opt/openjdk@25`.

## Summary

| Step | File | Verdict |
|---|---|---|
| 22 | 0022-dns-in-practice.html | **Needs fixes**: one hands-on step no longer shows what it promises (P1) |
| 23 | 0023-http1-anatomy.html | Needs fixes: lab spec is ambiguous (P2) |
| 24 | 0024-http-semantics.html | Ready (one P3) |
| 25 | 0025-cookies-and-state.html | Ready (P3s only) |
| 26 | 0026-cors-and-sop.html | Ready (P3s only) |
| 27 | 0027-http2.html | Needs fixes: the lab tests can't catch wrong solutions (P2) |
| 28 | 0028-http3-and-quic.html | Needs fixes: inaccurate QUIC loss-recovery claim (P2) |

**Counts: P1 = 1, P2 = 3, P3 = 12. Uncertain = 3.**

Script checks:
- `validate_labs.py`: all 7 labs pass.
- `check_starters.py`: all 7 starters fail as intended. The 0025 starter crashes with an NPE instead of printing FAIL lines; see F11.
- `audit_course.py`: clean.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence | Suggested fix |
|---|---|---|---|---|---|
| F1 | **P1** | Step 22, `0022-dns-in-practice.html:150-151` | The negative-caching step tells the learner to run `dig no-such-name-12345.example.com` and "Look for `status: NXDOMAIN`". **example.com now returns `NOERROR`**, not NXDOMAIN, from every resolver. The zone is on Cloudflare (`elliott.ns.cloudflare.com`), which signs with compact denial of existence ("black lies", RFC 9824) and turns NXDOMAIN into NODATA. A learner following the step literally sees the opposite of what the lesson promises. | Check run: `dig no-such-name-12345.example.com` with the default resolver, `@1.1.1.1` and `@8.8.8.8` → `status: NOERROR` every time, with authority `example.com. 1800 IN SOA elliott.ns.cloudflare.com. dns.cloudflare.com. … 1800`. Control: `dig no-such-name-12345.iana.org` → `status: NXDOMAIN`, SOA `… 3600`. Same for `isc.org` → NXDOMAIN. | Use `dig no-such-name-12345.iana.org` (or `isc.org`, already used in step 7). Optionally add one line: some signed zones (Cloudflare) answer NOERROR/NODATA for names that don't exist; that answer is negatively cached too. |
| F2 | P2 | Step 27, `0027-http2.html:255-287` (lab harness) | The tests use one frame, `00 00 10 00 01 00 00 00 03`. Every multi-byte field is zero except its lowest byte, and the R bit is 0. The labels "24-bit payload length decoded" and "R-bit stripped" are therefore never exercised, so wrong solutions pass. | Scratch check: a solution with `length = b[2]; type = b[3]; flags = b[4]; streamId = b[8];` (ignores the high bytes and the R bit) → `SUMMARY:3/3`. | Add a second frame with a large length and the R bit set. Example: `{0x01,0x02,0x03, 0x01, 0x04, (byte)0x80,0x00,0x01,0x01}` → length 66051, type 1 (HEADERS), flags 4 (END_HEADERS), streamId 257. Assert all four fields. |
| F3 | P2 | Step 23, `0023-http1-anatomy.html:234` (starter comment) vs tests at `:293`, `:301` | The spec says only "Parse raw HTTP/1.1 request…; extract … header key-value pairs". The tests look up `headers.get("host")` and `headers.get("accept")`, which silently requires **lowercased keys**. A correct parser that keeps the original header-name case fails 2 of 3 tests, with no hint until the third hint. | Scratch check: a correct parser that stores `Host`/`Accept` as received → `PASS Test 1, FAIL Test 2, FAIL Test 3, SUMMARY:1/3`. | State the contract in the starter: "store header names lowercased (names are case-insensitive, RFC 9110 §5.1)". Optionally, also accept a `TreeMap(String.CASE_INSENSITIVE_ORDER)`. |
| F4 | P2 | Step 28, `0028-http3-and-quic.html:67` | "Each stream has its own independent sequence numbering **and packet loss recovery**." Loss detection, ACKs and congestion control in QUIC are per **connection** (per packet-number space), not per stream. Only stream *ordering and delivery* (by stream offset) is independent. The quiz answer ("each QUIC stream is ordered on its own") is correct, but the prose teaches a wrong model that would come out in an interview. | RFC 9000 §2.2 / §12.3: packet numbers are per packet-number space. RFC 9002 §2–3 (https://www.rfc-editor.org/rfc/rfc9002.html): loss detection runs on packets per packet-number space, and congestion control is per path or connection. Stream data is ordered by offset (RFC 9000 §2.2). | "Each stream is ordered by its own byte offsets. QUIC detects loss per packet for the whole connection, but retransmitted data goes back only to the stream it belonged to, so only Stream 1 waits." |
| F5 | P3 | Step 22, `:79` and `:150` | "resolvers cache the 'no' for the SOA's negative TTL" / "Its last number is the negative TTL". RFC 2308 §5 says the negative TTL is min(SOA record TTL, SOA MINIMUM). The course's own reference sheet says exactly that, so the two are inconsistent. | RFC 2308 §5 (https://www.rfc-editor.org/rfc/rfc2308#section-5). `reference/web-and-crypto.html`: "cached for min(SOA TTL, SOA MINIMUM)". | "…its last number (MINIMUM), capped by the SOA record's own TTL, is the negative TTL." |
| F6 | P3 | Step 22, `:94` | "A validating resolver (1.1.1.1, 8.8.8.8, **most ISP resolvers**)" overstates the case. Globally, about 40% of users sit behind validating resolvers, and a large share of those are on public resolvers. | APNIC, Oct 2026 root-key-roll analysis: global validation rate 40.6% (https://blog.apnic.net/2026/10/21/rolling-the-root-key-what-happened/). | "(1.1.1.1, 8.8.8.8 and many ISP resolvers)". |
| F7 | P3 | Step 22, `:124-126` (fill-in) vs `:102` | The drill says Android Private DNS uses TCP 853. The lesson's own text says that on Android 11+ Google and Cloudflare are reached over DoH/HTTP3 (UDP 443). | Google Security Blog, July 2022 (DoH3 via Play system update, Android 11+): https://security.googleblog.com/2022/07/ | Reword the drill: "Which TCP port does DNS-over-TLS use?" |
| F8 | P3 | Step 23, `:64` | "(`Connection: keep-alive`, default in HTTP/1.1)" suggests the header is what turns persistence on. In HTTP/1.1 persistence is the default with no header at all; `keep-alive` is the HTTP/1.0 extension. | RFC 9112 §9.3: "HTTP/1.1 defaults to the use of persistent connections". | "(persistent by default in HTTP/1.1; HTTP/1.0 needed `Connection: keep-alive`)". |
| F9 | P3 | Step 23, `:90` (fill-in) vs quiz `:381` and `:44` | The drill accepts only `\r\n\r\n`, `CRLFCRLF` or `CRLF CRLF`. The lesson and the Q3 answer both describe the delimiter as "a standalone CRLF / empty line". A learner who types `\r\n` or `CRLF` is marked wrong (`assets/fill-in.js:41-46` does exact, case-sensitive matching). | Read of `fill-in.js` plus the lesson text. | Ask "what ends the header block?" and accept `\r\n\r\n`, `CRLF CRLF` and `empty line`, or reword the question so the answer is clearly the 4-byte sequence. |
| F10 | P3 | Step 24, `:149-150` | The command template already contains `W/"…"`, but the text says "paste your ETag value, quotes and W/ included". Pasting the full value into the placeholder gives `W/"W/"…""`, and the learner gets a confusing 200 instead of 304. | Wikipedia's ETag today is `W/"1dd40-…"`. Sending it verbatim returns `HTTP/2 304` (check run). | Use `-H 'If-None-Match: PASTE-ETAG-HERE'` with "paste the whole value, `W/` and quotes included". |
| F11 | P3 | Step 25, `0025-cookies-and-state.html:272-274` (harness) and tests | (a) The harness dereferences `a1.isSecure` without a null check, so the first run of the starter shows an NPE stack trace instead of FAIL lines. (b) The tests can't tell attribute parsing from substring search. | Scratch checks: the starter → `NullPointerException: Cannot read field "isSecure"`. A wrong `h.contains("Secure")` / `contains("HttpOnly")` solution → `SUMMARY:3/3`. That solution would wrongly flag `id=Secure` or `__Secure-x=1`. | Null-guard each test (`a1 != null && …`). Add a test such as `"__Secure-id=HttpOnly; Path=/"` → isSecure false, isHttpOnly false, sameSite "Missing". |
| F12 | P3 | Step 26, `0026-cors-and-sop.html:258` (spec) vs `:298-326` | The spec says `allowedOrigins` may contain `"*"`, but no test covers it, so a solution that ignores the wildcard passes. | Scratch check: `o.contains(origin) && ms.contains(m)` → `SUMMARY:3/3`. | Add a test: `Set.of("*")` with any origin and an allowed method → true. |
| F13 | P3 | Step 28, `:251-276` (harness) | The 8-byte varint (prefix `11`) is described but not tested. A solution that accumulates in an `int`, or mishandles 8 bytes, passes. | RFC 9000 Appendix A.1 test vectors include `c2 19 7c 5e ff 14 e8 8c` = 151,288,809,941,952,652 (https://www.rfc-editor.org/rfc/rfc9000#appendix-A.1). | Add that 8-byte vector. Optionally add the non-minimal `40 25` = 37. |
| F14 | P3 | Step 28, `:85` | "platform `HttpEngine` API (Android 14+)". It is API 34, and **also in S Extensions 7**, so it is available on some Android 12/13 devices through mainline updates. | https://developer.android.com/reference/android/net/http/HttpEngine: "Added in API level 34. Also in S Extensions 7". | "(API 34, also back-ported to Android 12+ through SDK Extensions 7)". |
| F15 | P3 | Fill-ins: Step 25 `:110,114,118`; Step 26 `:127,131,135`; Step 27 `:98,102,106`; Step 28 `:94` | `fill-in.js` matches exactly and case-sensitively (its own header comment says to list both spellings). These blanks list one spelling only, so `httponly`, `No`, `options`, `Odd`, `udp`, or `access-control-allow-origin` (exactly as curl prints it in Step 26) are marked wrong. Steps 22–24 list variants. | `assets/fill-in.js:12-14, 41-46`. | Add lowercase/capitalised alternatives with `|`, as Steps 22–24 do. |
| F16 | P3 | Step 28 (whole file); `reference/glossary.html` "HPACK / QPACK … Step 27"; `reference/web-and-crypto.html` comparison table | QPACK is never mentioned in Step 27 or Step 28 (grep count 0 in both). The glossary and the HTTP version table still present QPACK as HTTP/3's header compression and link it to Step 27. | `grep -c -i qpack lessons/0027-http2.html lessons/0028-http3-and-quic.html` → 0, 0. | Add one sentence to Step 28: HTTP/3 replaces HPACK with QPACK (RFC 9204), because HPACK assumes in-order delivery. |

## Uncertain items

- **U1. Step 22 `:65`:** "Only clients that query HTTPS records (modern browsers) follow [AliasMode]". Support is uneven:
  - Safari follows it.
  - Firefox fixed it only in Firefox 155 (Bugzilla 1869075, resolved fixed: https://bugzilla.mozilla.org/show_bug.cgi?id=1869075).
  - Chrome's current status is unclear. A Chromium CL titled "Implement complete HTTPS-RR support for AliasMode and ServiceMode records" (Oct 2025) exists, but I couldn't confirm that it landed.

  The lesson's wording is hedged and its conclusion (providers still flatten) holds. Consider "some browsers (Safari, recent Firefox)".
- **U2. Step 25 `:76`:** "Lax is Chrome's (and Edge's) default; Firefox and Safari do not default to Lax". MDN only says "some browsers use Lax as the default", without naming them. I believe the claim is right but did not find a primary source that names the browsers.
- **U3. Step 22 quiz Q5, last option's `data-why`:** "with QNAME minimisation the root only learns the TLD". This holds only if dns.google minimises QNAMEs. I did not verify Google Public DNS's current QNAME-minimisation behaviour. The option is wrong either way ("every authoritative nameserver"), so the answer key is unaffected.

## What I checked and found correct

- **Step 22:**
  - Record table. MX `1 smtp.google.com` is fine. The SRV answer matches live `dig` (`5 0 993 imap.gmail.com.`), and the PTR reversal is correct.
  - RFC 1034 §3.6.2 and RFC 1912 §2.4 quotes. RFC 9460 AliasMode at the apex.
  - JVM cache: `networkaddress.cache.ttl` default 30 s and negative 10 s (Oracle JDK 25 networking guide); `stale.ttl` defaults to 0 (JDK 25 `java.security`).
  - DoT TCP 853 / DoH 443 / DoQ UDP 853 RFCs. Android Private DNS modes and the DoH3 claim (Google Security Blog, 2022).
  - macOS `dig` is 9.10.6. `TYPE65 +short` prints hex.
  - Cloudflare DoH JSON: HTTPS record `alpn=h3,h2`; `isc.org` `"AD":true`; `dnssec-failed.org` `"Status":2` with an EDE comment.
  - System curl `--doh-url` works. Flush command is correct.
  - Java example run: cache hits 0.03 ms / 0.07 ms, matching the claim. Kotlin reads correctly.
  - Lab: 5 tests sensible; wrong "never expire" and "ignore case" solutions would fail. Quiz keys and `data-why` OK.
  - Spaced review: Steps 16 and 7, links and content correct.
- **Step 23:**
  - Message grammar. Chunk example `0x1a` = 26.
  - RFC 9112 §3.2 (400 without Host), §6.2 (MUST NOT send both CL and TE) and §6.3 (TE wins; treat as error).
  - Live: `nc` without Host → `HTTP/1.1 400 Bad Request`. With Host → 200 and `Transfer-Encoding: chunked`. LF-only and CRLF both work, and macOS `nc -c` exists ("Send CRLF as line-ending").
  - `RawHttpClient.java` run → "chunked". "Step 37 (Reverse Proxies)" and "Step 18" references are correct.
  - Quiz keys OK. Spaced review: Steps 17 (Reno) and 8 (T1 50%, T2 87.5%) correct.
- **Step 24:**
  - Method safety/idempotency table and status families (301/302 vs 303 vs 307/308).
  - Cache-Control directives, `s-maxage`, RFC 5861, weak comparison for If-None-Match (RFC 9110 §13.1.2).
  - Wikipedia sends exactly `s-maxage=86400, must-revalidate, max-age=3600`, and a conditional request returns `HTTP/2 304`. example.com honours `If-Modified-Since` → 304.
  - `ConditionalGet.java` run: RFC 9110 1,187,554 bytes → 304 with 0 bytes; example.com via Last-Modified → 304.
  - Idempotency-Key is still an active I-D (draft -09, 2026-11-21, datatracker). Lab OK. Quiz keys OK.
  - Spaced review: Steps 18 (Nagle × delayed ACK) and 9 (`mtr` is taught there) correct.
- **Step 25:**
  - Origin vs site, prefixes (MDN Set-Cookie), CHIPS, `SameSite=None` requires Secure.
  - Privacy Sandbox retirements of 17 Oct 2025 (Topics, Protected Audience, Attribution Reporting; CHIPS kept).
  - RFC 6265bis is in the RFC Editor queue and still unpublished (datatracker: draft -22, "In Final Review").
  - OkHttp `NO_COOKIES` default.
  - curl cookie-jar steps run: `#HttpOnly_` lines and the column order match; `> Cookie:` is sent.
  - Java/Kotlin snippets correct. Quiz keys OK, including Q4 same-site/cross-origin.
  - Spaced review: Steps 19 and 10 (WebSocket and keepalive are taught in Step 10's text) correct.
- **Step 26:**
  - Origin table. Simple vs preflighted rules. Credentialed `*` rejection, never reflecting Origin, `Vary: Origin`.
  - Max-Age caps (Chrome 2 h, Firefox 24 h). "CORS is not CSRF protection".
  - Live GitHub preflight: `HTTP/2 204`, `allow-origin: *`, no `Allow-Credentials`, `max-age: 86400`. `Preflight.java` run matches.
  - Quiz keys OK. Spaced review: Steps 20 and 11 correct.
- **Step 27:**
  - HPACK static table indices 2, 4, 7 and the 61 entries (RFC 7541 App. A).
  - `HpackStaticLookup.java` output matches what the lesson shows (~40 bytes).
  - Odd client stream IDs, GOAWAY semantics.
  - Server push disabled in Chrome 106 (developer.chrome.com/blog/removing-push).
  - RFC 9218 priorities. Rapid Reset CVE-2023-44487 and 398M rps.
  - Live: Cloudflare `HTTP/2 103` then `200`; `ALPN: server accepted h2`.
  - Kotlin `v and 0x80 != 0` parses correctly (infix binds tighter than `!=`).
  - Quiz keys OK. Spaced review: Step 21 (root-servers.org shows 2,060 instances, so "about 2,000" holds) and Step 12 correct.
- **Step 28:**
  - 1-RTT vs 2-RTT setup, 0-RTT replay and 425 (RFC 8470), CID 0–20 bytes, path validation, Alt-Svc / HTTPS RR discovery.
  - `/usr/bin/curl --http3` prints exactly the error shown.
  - Homebrew curl 8.24.0 is keg-only and depends on libngtcp2/libnghttp3 (`brew info`).
  - Google `alt-svc` string matches exactly, including `h3-29`. `dig +short www.cloudflare.com TYPE65` hex prefix matches.
  - `QuicLongHeader.java` output matches the RFC 9001 App. A bytes. Varint test vectors match RFC 9000 A.1.
  - Quiz keys OK. Spaced review: Step 22 and Step 13 (macOS ephemeral range 49152–65535 = 16,384, from `sysctl`) correct.
- **All seven:** no CCNA § badges in this range (none expected for these developer-track steps).
