# Review 3: Steps 36–41 (independent read)

Reviewer scope: Steps 36–41 = lines 36–41 of `scripts/lesson-order.txt`:
`0073-mobile-and-edge-networking`, `0074-reverse-proxies-and-graceful-draining`, `0066-the-url-question`, `0067-network-diagnostic-playbook`, `0068-project-raw-socket-http-server-1`, `0069-project-raw-socket-http-server-2`.
Date: 2026-12-22. Machine: macOS, Apple Silicon. JDK 25.0.4.1 at `/opt/homebrew/opt/openjdk@25/bin/java`. `java` on PATH is 26.0.2.1. System curl is 8.14.1 with LibreSSL. dig is 9.10.6. Homebrew curl is not installed, and I did not install it.

## Summary

| Step | File | Verdict | P1 | P2 | P3 |
|---|---|---|---|---|---|
| 36 | 0073-mobile-and-edge-networking | Needs fixes (minor) | 0 | 1 | 5 |
| 37 | 0074-reverse-proxies-and-graceful-draining | Needs fixes | 0 | 2 | 1 |
| 38 | 0066-the-url-question | Ready (P3 only) | 0 | 0 | 2 |
| 39 | 0067-network-diagnostic-playbook | Needs fixes | 0 | 2 | 1 |
| 40 | 0068-project-raw-socket-http-server-1 | Ready | 0 | 0 | 0 |
| 41 | 0069-project-raw-socket-http-server-2 | Needs fixes (minor) | 0 | 1 | 5 |
| **Total** | | | **0** | **6** | **14** |

Automated checks were all green for the six lessons:
- `validate_labs.py`: 4/4, 12/12, 8/8, 10/10, 9/9 and 16/16 pass.
- `check_starters.py`: every starter fails, as intended.
- `audit_course.py`: no issues in range.

## Findings

| ID | Sev | Step/file:line | Problem | Evidence (quote + source URL or check run) | Suggested fix |
|---|---|---|---|---|---|
| R3-36-1 | P2 | Step 36 · 0073:121 | Hands-on step 3 says the first line of `curl -sI --http3-only https://cloudflare.com` "should read `HTTP/3 200`". cloudflare.com answers with a 301 redirect to www, so the learner sees `HTTP/3 301` and may think the step failed. | Ran `curl -sI --http2 https://cloudflare.com` → `HTTP/2 301`, `Location: https://www.cloudflare.com/`, `alt-svc: h3=":443"`. The redirect does not depend on the protocol. | Use `https://www.cloudflare.com/`, or say "should start with `HTTP/3` (a 301 to www is fine)". Do the same for the `--http2` comparison. |
| R3-36-2 | P3 | Step 36 · 0073:120 | `curl -6 …` has no note for networks without IPv6. Many home and café networks have none, so the learner gets `curl: (7) Couldn't connect` with no explanation. | Lesson text has no caveat. Syntax checked: `curl -6 -o /dev/null -s -w …` runs fine on a dual-stack network. | Add: "If `-6` fails to connect, your network has no IPv6. That is the case Happy Eyeballs exists for." |
| R3-36-3 | P3 | Step 36 · 0073:378 vs 0073:93 | The Q4 distractor's `data-why` says "a leaf pin breaks at every certificate renewal". Four lines earlier, the callout tells the learner to pin "your own server key, reused across renewals", which is a leaf key that does not break. | Lesson lines 93 and 378. Android guidance says to include "at least one key that's fully in your control" (https://developer.android.com/privacy-and-security/security-ssl). | Change the why to "a leaf *certificate* hash changes at every renewal (64-day Let's Encrypt certs from Feb 2027); only an SPKI pin on a key you reuse survives". Or reword the option to say "certificate hash". |
| R3-36-4 | P3 | Step 36 · 0073:160–168 (Kotlin) | The code uses `registerNetworkCallback(request)` and evicts the pool in `onAvailable` "if switching from Wi-Fi to 5G". That callback fires when *any* matching network appears. On devices that keep cellular up in the background, it does not fire at the moment the default network switches, so eviction may never happen at handoff. | Android documents `registerDefaultNetworkCallback` for tracking default-network changes (https://developer.android.com/develop/connectivity/network-ops/reading-network-state). Reviewed by reading; Kotlin not compiled, per the learner's choice. | Use `connectivityManager.registerDefaultNetworkCallback(callback)` for the eviction, and keep the captive-portal logging in `onCapabilitiesChanged`. |
| R3-36-5 | P3 | Step 36 · 0073:184, harness 0073:243–291 | The lab spec defines a tie rule ("lower start index wins"), but no test covers it. A solution that uses `<=` and lets the later index win still passes 4/4. | Read the harness: no two reachable candidates finish at the same time. | Add a test, for example v6 latency 300 and v4 latency 50: both finish at 300 ms, so v6 must win. |
| R3-36-6 | P3 | Step 36 · 0073:93, 379 vs Step 31 · 0031:104 | Inconsistent pinning advice. Step 31 says "pin the CA or public key, never the leaf certificate". Step 36 says not to pin a CA intermediate (Q4: "CAs rotate intermediates without asking you"). | 0031-pki-and-certificates.html line 104; 0073 lines 93 and 379. | Align Step 31 with Step 36: "pinning isn't recommended; if forced, pin keys you control plus a backup (Step 36)". |
| R3-37-1 | P2 | Step 37 · 0074:135–151 (Kotlin/Ktor) | The Ktor example doesn't do what it claims. `embeddedServer(...).start()` registers Ktor's **own** JVM shutdown hook, which calls `stop()` at once on SIGTERM. The JVM runs all shutdown hooks concurrently, so the server stops while the app's hook is still in `Thread.sleep(5_000)`. The "keep serving while load balancers notice" window never happens. | Ktor source `EmbeddedServerJvm.kt`: the first statement of `start(wait)` is `addShutdownHook { stop() }` (https://github.com/ktorio/ktor/blob/main/ktor-server/ktor-server-core/jvm/src/io/ktor/server/engine/EmbeddedServerJvm.kt). Disabled only by `-Dio.ktor.server.engine.ShutdownHook=false` (`ShutdownHookJvm.kt`). `Runtime.addShutdownHook` javadoc: hooks are started "in some unspecified order and let them run concurrently". | Add `System.setProperty("io.ktor.server.engine.ShutdownHook", "false")` before `embeddedServer` (or pass the `-D` flag) and say why. Or keep Ktor's hook and set the engine's `shutdownGracePeriod`, plus a Kubernetes `preStop` sleep for propagation. |
| R3-37-2 | P2 | Step 37 · 0074:25–33, 75, 77 | Pedagogy: the "Warm-up · from earlier sessions" asks about Kubernetes `Terminating` pods, kube-proxy, ingress controllers and `preStop`. None of Steps 1–36 teaches these: kube-proxy, EndpointSlice and preStop do not appear in any earlier lesson, and Kubernetes is only named in passing in Steps 31, 33 and 35. The key points copy section 4 of this same lesson, so this is a preview, not recall. Section 4 then uses EndpointSlice, kube-proxy, `preStop` and `terminationGracePeriodSeconds` with no definition and no forward reference to Part 2. | `grep -i 'preStop\|kube-proxy\|EndpointSlice'` over Steps 1–36 finds none. NOTES.md convention 7 says the Warm-up "recalls 1–2 ideas from the last few steps". | Replace the warm-up with real recall, e.g. Step 27's HTTP/2 GOAWAY graceful-drain half, or Step 34's retries/timeouts. In section 4, add one sentence defining a pod, kube-proxy and preStop, with a forward reference to the Part 2 Kubernetes steps. |
| R3-37-3 | P3 | Step 37 · 0074:6, 14, 22 | The `<title>` and nav say "L7 Routing", but the h1 says "Request Smuggling", and the lesson has no L7-routing section. The win says you will "implement zero-502 SIGTERM graceful shutdown", but that implementation is Step 41's lab. | Lesson lines 6, 14 and 22; nav links in 0073:427 and 0066:502. | Make the titles match ("Reverse Proxies, Request Smuggling & Graceful Draining") and rerun `build_nav.py`/`sync_index.py`. Change the win to "design … (you build it in Step 41)". |
| R3-38-1 | P3 | Step 38 · 0066:476–479 | The spaced-review item "From Step 23" asks about CL+TE request smuggling, which Step 37 (the step right before) just taught in depth. The spacing effect is lost, and it reads as a repeat. | Step 37 sections 2 and 3, plus its lab, cover CL.TE. | Pick a different Step 23 idea: the Host header's role, persistent connections, or why one-request-at-a-time led to HTTP/2. |
| R3-38-2 | P3 | Step 38 · 0066:79, 100, 130 | Words marked `class="term"` (HSTS preload list, Maglev, CSSOM) have no glossary entry. X-Forwarded-For (Steps 37 and 41) and CLAT/464XLAT (Step 36) are also missing. | Script check of `<strong class="term">` against `<dt>` in `reference/glossary.html`. No `<dt>` contains HSTS, Maglev, CSSOM, X-Forwarded or CLAT. | Add short glossary entries for HSTS (preload), Maglev, X-Forwarded-For, 464XLAT/CLAT and CSSOM. |
| R3-39-1 | P2 | Step 39 · 0067:93–97, 215; lab solution 0067:377 | The table maps "`Operation timed out` on connect (`ETIMEDOUT`)" to `SocketTimeoutException: Connect timed out`. That exception appears only when *Java's own* connect timeout fires. With no Java timeout (`new Socket(host, port)`, or HttpURLConnection's default of 0), the kernel's ETIMEDOUT surfaces as **`java.net.ConnectException: Operation timed out`** (Linux: "Connection timed out"). The lab classifies a `ConnectException` whose message lacks "refused" as `UNKNOWN`, so the learner learns to misread a very common production stack trace. | Ran on JDK 25 with a scratch `NoTimeout.java`: `socket.connect(new InetSocketAddress("192.0.2.1", 443))` with no timeout printed `java.net.ConnectException: Operation timed out after 75s`. The lesson's own `SocketErrors.java` (2 s timeout) printed `SocketTimeoutException: Connect timed out`. | In the table, list both: "`SocketTimeoutException: Connect timed out` (your timeout fired) or `ConnectException: Operation timed out` / `Connection timed out` (no timeout set; the OS gave up after ~75 s on macOS)". Add a lab test `("java.net.ConnectException", "Operation timed out") → CONNECT_TIMEOUT` and update the solution and hints. |
| R3-39-2 | P2 | Step 39 · 0067:90–91, 214 | "A firewall *REJECT* rule, or a Kubernetes Service with no ready endpoints, sends the same RST." By default both send **ICMP port-unreachable**, not a TCP RST. The client kernel reports that as ECONNREFUSED too, so the error text is right, but the "on the wire" column (what tcpdump in step 6 shows) is wrong. | iptables-extensions(8), REJECT: "The default is icmp-port-unreachable." kube-proxy installs `-j REJECT` with icmp-port-unreachable for Services with no endpoints (e.g. https://bugzilla.redhat.com/show_bug.cgi?id=1782857; https://github.com/kubernetes/kubernetes/pull/74394). | Change it to "…sends an RST or an ICMP port-unreachable; the client reports both as Connection refused". Make the same change in the Free Recall key points (line 214). |
| R3-39-3 | P3 | Step 39 · 0067:441 vs 0067:157 | The spaced-review key point from Step 24 says "`502`: the proxy *reached the upstream app*, but got an invalid or reset response". This lesson (line 157) says nginx and ALB also return 502 when the upstream *refuses* the connection. A learner comparing the two sees a contradiction. The item also overlaps this lesson's own quiz Q3 and fill-in 3. | Step 24 line 88 has the narrower definition. Step 41 check 7 (run below) confirms a refused upstream gives 502. | Widen Step 24's 502 line (and the spaced key point) to "couldn't get a valid response: refused, reset, early close or garbage", and pick a different Step 24 question for this box (e.g. idempotency keys or 304). |
| R3-41-1 | P2 | Step 41 · 0069:100 | "A request with `Transfer-Encoding` gets `501 Not Implemented` and a close (RFC 9112 §6.1 allows that)." §6.1 allows 501 only for a transfer coding the server *does not understand*. For chunked, RFC 9112 §7.1 says "A recipient MUST be able to parse and decode the chunked transfer coding." The status a server may use to refuse a body without Content-Length is **411 Length Required** (§6.3). | RFC 9112 §6.1: "A server that receives a request message with a transfer coding it does not understand SHOULD respond with 501". §7.1: "A recipient MUST be able to parse and decode the chunked transfer coding". §6.3: "A server MAY reject a request that contains a message body but not a Content-Length by responding with 411 (Length Required)". (https://www.rfc-editor.org/rfc/rfc9112.html) | Answer `411 Length Required` (and close) for chunked request bodies, and keep 501 for unknown codings. Or state plainly: "a deliberate shortcut; a conforming server must decode chunked". Update `readBody` in the reference server (line 781) to match. |
| R3-41-2 | P3 | Step 41 · 0069:51 | "Its stack reserves about 1 MB of virtual address space by default." On the learner's Mac (macOS/aarch64) the HotSpot default is 2 MB. 1 MB is the Linux x64 default. | `/opt/homebrew/opt/openjdk@25/bin/java -XX:+PrintFlagsFinal -version` → `ThreadStackSize = 2048 {pd product} {default}`. | "about 1–2 MB (1 MB on Linux x64, 2 MB on macOS/Apple Silicon)". |
| R3-41-3 | P3 | Step 41 · 0069:97 vs reference 0069:759–771 | The text says the server closes "always after an error you answered with 4xx/5xx". The reference server keeps the connection alive after 404, 405 and 403, and closes only on parse/framing errors (`serveOne` returns `false` only in the `HttpError` path). | Ran the reference: `curl -v` on `/` then `/nope.txt` reuses the connection, and the 404 carries `Connection: keep-alive`. | Reword: "always after a request you couldn't parse or frame (400, 413, 431, 501), and during a drain". |
| R3-41-4 | P3 | Step 41 · 0069:215 | "Kubernetes 1.34+: built-in sleep action; older: exec a sleep binary". The `preStop` `sleep` action has been beta and **on by default since 1.30**, and reached stable in 1.34. So "older" means before 1.30. | KEP-3960 milestones: alpha v1.29, beta v1.30, stable v1.34 (https://www.kubernetes.dev/resources/keps/3960/). Kubernetes blog: the sleep action "has been enabled by default, starting from Kubernetes v1.30" (https://kubernetes.io/blog/2025/05/14/kubernetes-v1-33-updates-to-container-lifecycle/). | "(Kubernetes 1.30+: built-in sleep action, GA in 1.34; older clusters: exec a sleep binary)". |
| R3-41-5 | P3 | Step 41 · reference `proxy()` 0069:836–864 | Two small proxy gaps against what the text promises. (a) If the upstream sends a partial head and closes, or resets, `readHead` throws `EOFException`/`SocketException`, which escapes to `handleConnection`. The client gets an empty reply instead of the 502 that line 166 promises. (b) The upstream status line is relayed verbatim (`HTTP/1.0 200 OK` from Python's http.server). An intermediary should send its own version. | Ran the reference on ports 18080/19000. (a) Ran `printf 'HTTP/1.1 200 OK\r\nContent-Type: text/plain\r\n' \| nc -l 127.0.0.1 19000`, then `curl /api/x` → curl exit 52 (empty reply); with no backend → 502. (b) Check 7's output starts `HTTP/1.0 200 OK`. RFC 9110 §6.2: when forwarded, "the protocol version is updated to reflect the version used by that intermediary". | (a) Catch `IOException` (not only `HttpError`) around the upstream head read and answer 502. (b) Rewrite the status line to `HTTP/1.1 <code> <reason>`. Either fix can also be a short "production gap" note. |
| R3-41-6 | P3 | Step 41 · 0069:309, 328–329; harness 0069:471–484 | Part A's spec requires "answer 400 for a target that is not a valid URI path starting with /", but no test covers it. A solution that skips the 400 path still passes 16/16. | Read the harness: tests A1–A5 cover 200 and 403 only. | Add one test, e.g. `resolve(root, "/a b")` or `"*"` → 400. |

## Uncertain items

- **Step 39 · 0067:115, macOS Local Network privacy → `EHOSTUNREACH`/`NoRouteToHostException`.** This matches my understanding of Apple TN3179, but I could not get the technote body through the fetch tool to quote it. I did not test it, because that needs a LAN target.
- **Step 41 · 0069:213, Docker shell-form ENTRYPOINT.** The lesson repeats the Docker docs: "/bin/sh is PID 1 and doesn't forward the signal". However, current dash (0.5.11+) and bash exec the last simple command of `sh -c`, so `java` often ends up as PID 1 anyway. The advice (use exec form) stays right; the absolute claim may be overstated. Not tested, because Docker isn't set up until Part 2.
- **Step 38 · 0066:86, "Browsers now ask for A, AAAA and HTTPS records in parallel."** True for Safari and for Chrome/Firefox with secure DNS. I could not confirm that Chrome does it with every system-resolver configuration.
- **Step 36 · 0073:54, LTE/5G radio "power tail 5–15 seconds".** Plausible, but I found no primary source to confirm the range.

## What I checked and found correct

- **Step 36 (0073).** Checked:
  - RFC 8305 numbers: 50 ms Resolution Delay; 250 ms Connection Attempt Delay with a 100 ms recommended minimum, a 10 ms floor and a 2 s cap; interleaving and first-connected-wins.
  - QUIC CIDs (0–20 bytes), PATH_CHALLENGE with 8 bytes, new CIDs on migration.
  - NAT64/DNS64 RFC 6146/6147, `64:ff9b::/96`, CLAT.
  - OkHttp: fast fallback on by default since 5.0.0-alpha.11; 5.5.1 dated 2026-10-22; 5.5.0 ECH opt-in on Android 17; no HTTP/3 (CHANGELOG.md).
  - HttpEngine: API 34 (also S Extensions 7), QUIC on by default.
  - Android: user CAs ignored for API 24+; CT opt-in on Android 16 and default on API 37; ECH default for API 37; pinning "not recommended" (security-ssl page).
  - Let's Encrypt: 64-day certs on 10 Feb 2027, 45 days on 16 Feb 2028. HEv3 is in WG Last Call.
  - Ran: `dig` AAAA/A; curl `-4`/`-6` timing; system curl's `--http3-only` error text matches; the SPKI-pin pipeline works with LibreSSL; Homebrew curl formula is keg-only with ngtcp2/nghttp3.
  - Lab: 4/4. Wrong interleave and wrong no-stagger solutions fail. Quiz answers and `data-why` are correct apart from R3-36-3. Spaced items from Steps 30, 21 and 1 are answerable from their sources, and the links are right.
- **Step 37 (0074).** Checked:
  - RFC 9110 §7.6.1 hop-by-hop MUST/SHOULD list; RFC 9112 §6.1 (CL+TE: reject or use TE, must close) and §6.3 (400 cases, identical CL repeats).
  - nginx XFF and realip behaviour; ALB 60 s idle timeout and AWS's keep-alive advice; Kubernetes endpoint not-ready on termination, and a grace period that includes preStop.
  - The Java XFF parser agrees with the lab and quiz Q1. Ran `httpbin.org/headers`: it works.
  - Lab: 12/12. Tests match the spec, and an off-by-one XFF solution fails test 10. Spaced items from Steps 31, 22 and 2 are verified against their sources.
- **Step 38 (0066).** Checked:
  - `google.com` → 301 to www (ran curl).
  - `dig +short www.google.com TYPE65` gives exactly `\# 13 00010000010006026832026833`, and dig is 9.10.6. `curl -Iv` lines "SSL connection using TLSv1.3" and "ALPN: server accepted h2" match.
  - Root server counts, Maglev (NSDI 2016, 5-tuple hashing), X25519MLKEM768, HTTPS RR (RFC 9460).
  - Ran `UrlTimeline.java` on JDK 25: the output shape matches.
  - Lab RTT model is correct (430/330/230/300/200/100/100); 8/8. Quiz is correct. Spaced items from Steps 32 and 3 are verified (Step 3's 128 ms × 15 ≈ 2 s is in its source).
- **Step 39 (0067).**
  - Ran `nc -zv 127.0.0.1 59999` → the exact "connectx … Connection refused" text.
  - `time nc -zv -G 2 192.0.2.1 443` → "Operation timed out" at 2.004 s. `-w 2` is still hanging after 12 s, which confirms macOS nc ignores it for the connect.
  - `ping -D -s 1473` → `sendto: Message too long`; `-s 1472` works.
  - Ran `SocketErrors.java` on JDK 25: all four lines match the table and the lab strings, including "Connection refused (connect failed)".
  - nginx/ALB 502 vs 504 mapping is correct. Lab: 10/10. Quiz is correct. Spaced items from Steps 33 and 4 are verified.
- **Step 40 (0068).**
  - Filled the skeleton's TODOs with the hint's `readHead`, a simple `route` and the lab solution, then ran every acceptance check on JDK 25 (port 18081):
    - 200 with `Content-Length: 27` (the String is 25 chars), `wc -c` = 27;
    - JSON 200, 404, and 405 with `Allow: GET`;
    - `nc`: missing Host → 400, HTTP/1.0 → 200, `Host :` → 400, two Hosts → 400, HTTP/2.0 → 505;
    - a silent `nc` blocks curl ≈ 9–10 s.
  - RFC 9112 §3.2 and §5.1 citations are exact. The Turkish-locale test catches `toLowerCase()`. "plain `java` is 26" is true on this machine.
  - Lab: 9/9. Quiz is correct. Spaced items from Steps 34, 25 and 5 are verified.
- **Step 41 (0069).**
  - Ran the reference server on JDK 25 (ports 18080/19000, since 8080 was busy with another process). Checks 1–9 all behave as written:
    - curl returns in ms despite an idle `nc`;
    - "Re-using existing http: connection" appears with curl 8.14.1;
    - index.html served with HEAD support; 403 for `..` and `%2e%2e`;
    - `/healthz` 200;
    - the `nc -l` backend shows exactly the forwarded headers, and the request gets 504 at 10.0 s;
    - the Python backend proxies, and 502 once it stops;
    - SIGTERM → 503 with `Connection: close`, the listener closes at 3 s, the slow request finishes 200, and the logs match;
    - SIGKILL → curl (52).
  - `Hook.java` prints the hook lines on TERM, and the virtual thread reports daemon `true`.
  - Checked JEP 444/491, C10K 1999, JVM shutdown-hook semantics, and the Kubernetes and Docker grace defaults. Lab: 16/16. Quiz is correct. Spaced items from Steps 35, 26 and 6 are verified.
- CCNA § badges: none in this range.
