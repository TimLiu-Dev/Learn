# ex19: with whom are you talking? (Lesson 19)

Run the commands in the `practice` folder.

## Part 1: a client that asks

1. **Read** `ex19/starter/src/main/kotlin/ex19/ApiClient.kt`. Which of the two questions from the lesson does it ask?
2. **Run:** `./gradlew :ex19:starter:test`. The judge starts real TLS servers on your computer: the real one, one in the middle, and one with a certificate for another name.
3. **Repair** the client. Rules:
   - Do not write your own check of certificates. Tell the platform whom to trust, with `KeyStore` and `TrustManagerFactory`.
   - Pinning comes *in addition* to the normal checks, never instead of them.
   - The token may leave the client only after all checks.
4. **Compare** with `ex19/solution/`.

In an Android app you would write only XML instead. You do it in code here, to see what the XML saves you.

## Part 2: look into your own traffic

You need an emulator, a debug build of an app that you own, and [ZAP](https://www.zaproxy.org/download/).

1. In ZAP: Options, Network, Server Certificates. Save the root certificate as `app/src/debug/res/raw/debug_ca.cer`.
2. Add `<debug-overrides>` as in the lesson, and build a debug version.
3. Set the proxy in the emulator (Settings, Network and internet, the Wi-Fi, proxy) to `10.0.2.2` and the port of ZAP.
4. Use the app. List all hosts it talks to. Is there one that you do not know?
5. Remove the proxy afterwards.

**Questions for your notes**

- Why does the same app refuse the proxy in the release build?
- Which requests contained more personal data than the server needs?

**Portfolio:** `findings/ex19.md`: the finding for the starter ([MASWE-0027](https://mas.owasp.org/MASWE/MASVS-NETWORK/MASWE-0027/)), and half a page with your decision for or against pinning in SplitSafe, with reasons.
