// M6 · The Ledger That Never Loses a Cent: the black-box checker.
//
//   java check/Check.java <path-to-launcher> [--stage N]
//
// It starts your finished server (build/install/ledger/bin/ledger from ./gradlew installDist) as
//   ledger --port <free port> --db <temp dir>/stageN.db
// talks to it over HTTP on 127.0.0.1, and always stops it again. Every stage gets a fresh database,
// except where a stage restarts the server on the same file on purpose. Stages 1..N run in order and
// it stops after the first stage with a FAIL. Only the rules of the spec are checked, never timing
// details or the exact wording of messages, so a correct server passes every time.

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class Check {
    static final int STAGES = 7;
    static final String[] STAGE_NAMES = {
        "", "accounts and validation", "single transfers", "idempotency keys", "concurrency hammer",
        "keyset pagination", "crash with kill -9", "migrations"
    };
    static final String P = "https://ledger.example/problems/";

    static Path launcher;
    static Path dir;
    static int passed = 0, failed = 0;
    static boolean stageFailed = false;
    static Server current;                       // the running server, stopped by the shutdown hook
    static final HttpClient http = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(10)).build();

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: java check/Check.java <path-to-launcher> [--stage N]");
            System.out.println("  e.g. java check/Check.java app/build/install/ledger/bin/ledger --stage 1");
            System.exit(2);
        }
        launcher = Path.of(args[0]).toAbsolutePath();
        int upTo = STAGES;
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--stage") && i + 1 < args.length) upTo = Integer.parseInt(args[++i]);
        }
        upTo = Math.max(1, Math.min(STAGES, upTo));
        dir = Files.createTempDirectory("m6check");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { if (current != null) current.kill9(); }));

        if (!Files.isExecutable(launcher)) {
            fail(1, "finds the launcher", "no executable file at " + launcher,
                "hint:     run ./gradlew installDist first; the launcher is app/build/install/ledger/bin/ledger "
                    + "(application { applicationName = \"ledger\" } in app/build.gradle.kts).");
            summary(1);
            return;
        }

        for (int stage = 1; stage <= upTo; stage++) {
            stageFailed = false;
            System.out.println("── stage " + stage + ": " + STAGE_NAMES[stage]);
            try {
                switch (stage) {
                    case 1 -> stage1();
                    case 2 -> stage2();
                    case 3 -> stage3();
                    case 4 -> stage4();
                    case 5 -> stage5();
                    case 6 -> stage6();
                    case 7 -> stage7();
                    default -> { }
                }
            } catch (StageAbort a) {
                // already reported
            } finally {
                if (current != null) current.stop();
            }
            if (stageFailed) {
                if (stage < upTo) System.out.println("\nStopped after stage " + stage + " (" + STAGE_NAMES[stage]
                    + "): fix it before the next stage.");
                summary(stage);
                return;
            }
        }
        summary(upTo);
    }

    static void summary(int stage) {
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed (stages 1.." + stage + ")");
        System.out.println("server output is kept in " + dir);
        System.exit(failed == 0 ? 0 : 1);
    }

    // ───────────────────────────── stage 1: accounts ─────────────────────────────

    static void stage1() throws Exception {
        start(1, "stage1.db");
        Resp h = get("/health");
        check(1, "GET /health answers 200 with status \"ok\"", h.status == 200 && "ok".equals(h.field("status")),
            "expected: 200 {\"status\":\"ok\", ...}", "got:      " + h,
            "hint:     /health reports the server is up and which migrations ran (spec: Endpoints).");

        Resp r = post("/accounts", "{\"owner\":\"Ada Lovelace\",\"currency\":\"EUR\",\"openingBalance\":10000}");
        String req = "POST /accounts {\"owner\":\"Ada Lovelace\",\"currency\":\"EUR\",\"openingBalance\":10000}";
        boolean ok = r.status == 201 && r.isObject() && r.longField("id") != null
            && "Ada Lovelace".equals(r.field("owner")) && "EUR".equals(r.field("currency"))
            && Long.valueOf(10000).equals(r.longField("balance"));
        check(1, "creates an account (201 with id, owner, currency, balance)", ok,
            "request:  " + req + "\nexpected: 201 {\"id\":<integer>,\"owner\":\"Ada Lovelace\",\"currency\":\"EUR\",\"balance\":10000}",
            "got:      " + r, "hint:     the opening balance becomes the balance; money is a JSON integer of minor units.");
        if (stageFailed) return;
        long id = r.longField("id");
        check(1, "a created account comes back with Location: /accounts/{id} and Content-Type: application/json",
            ("/accounts/" + id).equals(r.header("location")) && r.header("content-type").startsWith("application/json"),
            "expected: Location: /accounts/" + id + " and Content-Type: application/json",
            "got:      Location: " + r.header("location") + ", Content-Type: " + r.header("content-type"), "");

        Resp g = get("/accounts/" + id);
        check(1, "GET /accounts/{id} returns the account", g.status == 200 && Objects.equals(g.json, r.json),
            "request:  GET /accounts/" + id + "\nexpected: 200 " + r.body, "got:      " + g, "");

        Resp trim = post("/accounts", "{\"owner\":\"  Grace Hopper \",\"currency\":\"USD\",\"openingBalance\":0}");
        check(1, "trims the owner and accepts an opening balance of 0",
            trim.status == 201 && "Grace Hopper".equals(trim.field("owner")) && Long.valueOf(0).equals(trim.longField("balance")),
            "request:  POST /accounts {\"owner\":\"  Grace Hopper \",\"currency\":\"USD\",\"openingBalance\":0}\n"
                + "expected: 201 with \"owner\":\"Grace Hopper\" and \"balance\":0", "got:      " + trim, "");

        Resp big = post("/accounts", "{\"owner\":\"Big\",\"currency\":\"JPY\",\"openingBalance\":1000000000000000}");
        Resp bigGet = big.status == 201 ? get("/accounts/" + big.longField("id")) : big;
        check(1, "stores the largest opening balance (10^15) exactly",
            big.status == 201 && Long.valueOf(1_000_000_000_000_000L).equals(bigGet.longField("balance")),
            "request:  POST /accounts {... \"openingBalance\":1000000000000000}\nexpected: 201, then GET shows \"balance\":1000000000000000",
            "got:      " + bigGet, "hint:     a long holds it exactly; a double would too, but only by luck. Keep money in long.");

        String[][] invalid = {
            {"{\"currency\":\"EUR\",\"openingBalance\":100}", "owner", "missing owner"},
            {"{\"owner\":\"   \",\"currency\":\"EUR\",\"openingBalance\":100}", "owner", "blank owner"},
            {"{\"owner\":\"" + "x".repeat(101) + "\",\"currency\":\"EUR\",\"openingBalance\":100}", "owner", "owner of 101 characters"},
            {"{\"owner\":42,\"currency\":\"EUR\",\"openingBalance\":100}", "owner", "owner that is a number"},
            {"{\"owner\":\"Ada\",\"openingBalance\":100}", "currency", "missing currency"},
            {"{\"owner\":\"Ada\",\"currency\":\"eur\",\"openingBalance\":100}", "currency", "lower-case currency"},
            {"{\"owner\":\"Ada\",\"currency\":\"EURO\",\"openingBalance\":100}", "currency", "four-letter currency"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\"}", "openingBalance", "missing openingBalance"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":-1}", "openingBalance", "negative openingBalance"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":12.5}", "openingBalance", "openingBalance 12.5 (a fraction)"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":1e3}", "openingBalance", "openingBalance 1e3 (exponent form)"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":\"100\"}", "openingBalance", "openingBalance \"100\" (a string)"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":1000000000000001}", "openingBalance", "openingBalance above 10^15"},
            {"{\"owner\":\"Ada\",\"currency\":\"EUR\",\"openingBalance\":99999999999999999999}", "openingBalance", "openingBalance bigger than a long"},
        };
        for (String[] c : invalid) {
            Resp bad = post("/accounts", c[0]);
            String hint = c[1].equals("openingBalance") && (c[2].contains("12.5") || c[2].contains("1e3"))
                ? "hint:     money is a JSON integer of minor units: check the token is an integer, never parse it as a double."
                : "hint:     validate every field before touching the database; say which field is wrong in \"field\".";
            expectProblem(1, "rejects " + c[2], "POST /accounts " + abbreviate(c[0]), bad, 400, "validation", c[1], hint);
        }
        expectProblem(1, "rejects a body that is not valid JSON", "POST /accounts {\"owner\":", post("/accounts", "{\"owner\":"),
            400, "malformed-json", null, "hint:     catch the JSON parser's exception and answer 400 malformed-json.");
        expectProblem(1, "rejects a JSON body that is not an object", "POST /accounts [1,2]", post("/accounts", "[1,2]"),
            400, "malformed-json", null, "hint:     the body must be a JSON object.");
        expectProblem(1, "GET /accounts/999999 is 404", "GET /accounts/999999", get("/accounts/999999"), 404, "not-found", null, "");
        expectProblem(1, "GET /accounts/abc is 404", "GET /accounts/abc", get("/accounts/abc"), 404, "not-found", null, "");
        expectProblem(1, "an unknown path is 404", "GET /nope", get("/nope"), 404, "not-found", null, "");
        Resp del = call("DELETE", "/accounts/" + id, null, Map.of());
        expectProblem(1, "DELETE /accounts/{id} is 405 with an Allow header", "DELETE /accounts/" + id, del, 405,
            "method-not-allowed", null, "hint:     RFC 9110: a 405 response lists the allowed methods in Allow.");
    }

    // ───────────────────────────── stage 2: transfers ─────────────────────────────

    static void stage2() throws Exception {
        start(2, "stage2.db");
        long a = account("Ada", "EUR", 10000), b = account("Bob", "EUR", 500), c = account("Cy", "USD", 1000);

        Resp t1 = transfer("s2-1", a, b, 2500, "\"rent\"");
        boolean ok = t1.status == 201 && t1.longField("id") != null && Long.valueOf(a).equals(t1.longField("from"))
            && Long.valueOf(b).equals(t1.longField("to")) && Long.valueOf(2500).equals(t1.longField("amount"))
            && "EUR".equals(t1.field("currency")) && "rent".equals(t1.field("memo"));
        check(2, "moves 2500 from A to B (201 with the transfer)", ok,
            "request:  POST /transfers {\"from\":" + a + ",\"to\":" + b + ",\"amount\":2500,\"memo\":\"rent\"}\n"
                + "expected: 201 {\"id\":<integer>,\"from\":" + a + ",\"to\":" + b + ",\"amount\":2500,\"currency\":\"EUR\",\"memo\":\"rent\"}",
            "got:      " + t1, "");
        balances(2, "after A→B 2500 the balances are A=7500, B=3000", Map.of(a, 7500L, b, 3000L), "");

        Resp t2 = transfer("s2-2", b, a, 1000, null);
        check(2, "a transfer without a memo has \"memo\": null", t2.status == 201 && t2.isObject()
                && ((Map<?, ?>) t2.json).containsKey("memo") && t2.field("memo") == null,
            "expected: 201 with \"memo\":null", "got:      " + t2, "hint:     memo is optional; send it back as JSON null.");
        balances(2, "after B→A 1000: A=8500, B=2000", Map.of(a, 8500L, b, 2000L), "");

        expectProblem(2, "refuses to overdraw: A→B 8501 is 409 insufficient-funds",
            "POST /transfers {\"from\":" + a + ",\"to\":" + b + ",\"amount\":8501}", transfer("s2-3", a, b, 8501, null),
            409, "insufficient-funds", null, "hint:     no balance may ever go below zero.");
        balances(2, "a refused transfer changes nothing", Map.of(a, 8500L, b, 2000L), "");
        Resp drain = transfer("s2-4", a, b, 8500, null);
        check(2, "may move the whole balance (A→B 8500 leaves A at 0)", drain.status == 201,
            "expected: 201 (balance == amount is allowed)", "got:      " + drain, "hint:     the rule is balance >= amount.");
        balances(2, "after draining A: A=0, B=10500", Map.of(a, 0L, b, 10500L), "");
        expectProblem(2, "A→B 1 from an empty account is 409", "POST /transfers {\"from\":" + a + ",\"to\":" + b + ",\"amount\":1}",
            transfer("s2-5", a, b, 1, null), 409, "insufficient-funds", null, "");
        expectProblem(2, "refuses EUR→USD: 422 currency-mismatch", "POST /transfers {\"from\":" + b + ",\"to\":" + c + ",\"amount\":100}",
            transfer("s2-6", b, c, 100, null), 422, "currency-mismatch", null, "hint:     same currency only; there are no exchange rates.");

        String[][] invalid = {
            {"{\"from\":" + b + ",\"to\":" + b + ",\"amount\":100}", "to", "a transfer to the same account"},
            {"{\"from\":" + b + ",\"to\":" + a + ",\"amount\":0}", "amount", "amount 0"},
            {"{\"from\":" + b + ",\"to\":" + a + ",\"amount\":-5}", "amount", "amount -5"},
            {"{\"from\":" + b + ",\"to\":" + a + ",\"amount\":12.5}", "amount", "amount 12.5"},
            {"{\"from\":" + b + ",\"to\":" + a + ",\"amount\":\"100\"}", "amount", "amount \"100\" (a string)"},
            {"{\"from\":" + b + ",\"to\":" + a + "}", "amount", "a missing amount"},
            {"{\"to\":" + a + ",\"amount\":100}", "from", "a missing from"},
            {"{\"from\":" + b + ",\"to\":" + a + ",\"amount\":100,\"memo\":\"" + "m".repeat(141) + "\"}", "memo", "a memo of 141 characters"},
        };
        int k = 10;
        for (String[] v : invalid) {
            expectProblem(2, "rejects " + v[2], "POST /transfers " + abbreviate(v[0]), post("/transfers", v[0], "s2-" + k++),
                400, "validation", v[1], "hint:     validate before opening a transaction; name the bad field in \"field\".");
        }
        expectProblem(2, "an unknown from account is 422 unknown-account (field from)", "POST /transfers {\"from\":999999,...}",
            transfer("s2-20", 999999, a, 100, null), 422, "unknown-account", "from", "");
        expectProblem(2, "an unknown to account is 422 unknown-account (field to)", "POST /transfers {...,\"to\":999999,...}",
            transfer("s2-21", b, 999999, 100, null), 422, "unknown-account", "to", "");
        balances(2, "the refused and invalid transfers changed nothing", Map.of(a, 0L, b, 10500L, c, 1000L), "");
        audit(2, "GET /audit: totals EUR 10500, USD 1000 and 3 transfers", Map.of("EUR", 10500L, "USD", 1000L), 3,
            "hint:     totals is the sum of balances per currency; transfers counts the rows in transfers.");
    }

    // ───────────────────────────── stage 3: idempotency ─────────────────────────────

    static void stage3() throws Exception {
        start(3, "stage3.db");
        long a = account("Ada", "EUR", 100000), b = account("Bob", "EUR", 0);

        Resp none = call("POST", "/transfers", "{\"from\":" + a + ",\"to\":" + b + ",\"amount\":1000}", Map.of());
        expectProblem(3, "a transfer without Idempotency-Key is 400 missing-idempotency-key",
            "POST /transfers (no Idempotency-Key header)", none, 400, "missing-idempotency-key", null,
            "hint:     read the header first: ex.getRequestHeaders().getFirst(\"Idempotency-Key\").");
        audit(3, "...and nothing was applied", Map.of("EUR", 100000L), 0, "");

        String body = "{\"from\":" + a + ",\"to\":" + b + ",\"amount\":1000,\"memo\":\"coffee\"}";
        Resp first = post("/transfers", body, "key-1");
        check(3, "the first request with key-1 is applied (201)", first.status == 201, "expected: 201", "got:      " + first, "");
        Resp again = post("/transfers", body, "key-1");
        check(3, "a retry with the same key and body replays the same result",
            again.status == 201 && Objects.equals(again.json, first.json),
            "request:  the same POST /transfers again with Idempotency-Key: key-1\nexpected: 201 " + first.body,
            "got:      " + again, "hint:     look the key up first; if it's there with the same request, answer with the stored transfer.");
        Resp reordered = post("/transfers", "{ \"memo\" : \"coffee\", \"amount\": 1000, \"to\": " + b + ", \"from\": " + a + " }", "key-1");
        check(3, "key order and whitespace don't make it a different request",
            reordered.status == 201 && Objects.equals(reordered.json, first.json),
            "request:  {\"memo\":\"coffee\",\"amount\":1000,\"to\":..,\"from\":..} with spaces, Idempotency-Key: key-1\nexpected: 201 " + first.body,
            "got:      " + reordered, "hint:     compare parsed values (a fingerprint of from|to|amount|memo), not raw bytes.");
        balances(3, "three requests with key-1 moved the money once: A=99000, B=1000", Map.of(a, 99000L, b, 1000L), "");
        audit(3, "...and made one transfer", Map.of("EUR", 100000L), 1, "");

        expectProblem(3, "key-1 with a different amount is 422 idempotency-key-reused",
            "POST /transfers {...\"amount\":2000...} with Idempotency-Key: key-1",
            post("/transfers", "{\"from\":" + a + ",\"to\":" + b + ",\"amount\":2000,\"memo\":\"coffee\"}", "key-1"),
            422, "idempotency-key-reused", null, "hint:     same key, different request: refuse it (IETF Idempotency-Key draft, 422).");
        expectProblem(3, "key-1 without the memo is also a different request",
            "POST /transfers {...\"amount\":1000} (no memo) with Idempotency-Key: key-1",
            post("/transfers", "{\"from\":" + a + ",\"to\":" + b + ",\"amount\":1000}", "key-1"),
            422, "idempotency-key-reused", null, "");
        balances(3, "the refused reuse changed nothing", Map.of(a, 99000L, b, 1000L), "");

        expectProblem(3, "key-2: B→A 5000 is 409 (B has 1000)", "POST /transfers {\"from\":" + b + ",\"to\":" + a + ",\"amount\":5000} key-2",
            transfer("key-2", b, a, 5000, null), 409, "insufficient-funds", null, "");
        Resp fund = transfer("key-3", a, b, 10000, null);
        check(3, "key-3: A→B 10000 is applied", fund.status == 201, "expected: 201", "got:      " + fund, "");
        Resp retry2 = transfer("key-2", b, a, 5000, null);
        check(3, "a refused request isn't remembered: retrying key-2 now succeeds", retry2.status == 201,
            "request:  POST /transfers {\"from\":" + b + ",\"to\":" + a + ",\"amount\":5000} with Idempotency-Key: key-2 again\n"
                + "expected: 201 (only successful transfers are stored with their key; B now has 11000)",
            "got:      " + retry2, "hint:     store the key in the same transaction as the transfer, and only when the transfer happens.");
        balances(3, "balances after key-2 and key-3: A=94000, B=6000", Map.of(a, 94000L, b, 6000L), "");

        for (int round = 1; round <= 5; round++) {
            String key = "race-" + round;
            List<Resp> rs = concurrently(16, i -> transfer(key, a, b, 100, null));
            Set<Long> ids = new HashSet<>();
            List<Resp> odd = new ArrayList<>();
            for (Resp r : rs) {
                if (r.status == 201) ids.add(r.longField("id"));
                else if (!(r.status == 409 && (P + "idempotency-key-in-flight").equals(r.field("type")))) odd.add(r);
            }
            boolean good = odd.isEmpty() && ids.size() == 1;
            check(3, "round " + round + ": 16 simultaneous requests with one key give one transfer id", good,
                "request:  16 × POST /transfers {\"from\":" + a + ",\"to\":" + b + ",\"amount\":100} with Idempotency-Key: " + key + ", all at once\n"
                    + "expected: every answer is 201 with the same transfer id (or 409 idempotency-key-in-flight)",
                "got:      " + ids.size() + " different ids " + ids + (odd.isEmpty() ? "" : "; other answers: " + odd.get(0)),
                hintFor(odd.isEmpty() ? "" : odd.get(0).body,
                    "hint:     check the key, move the money and store the key in ONE write transaction (BEGIN IMMEDIATE),\n"
                    + "          so a second request can't look the key up before the first one has stored it."));
            if (stageFailed) return;
        }
        balances(3, "the 80 racing requests moved 100 exactly 5 times: A=93500, B=6500", Map.of(a, 93500L, b, 6500L),
            "hint:     each extra 100 is a duplicate transfer from a request that didn't see the key.");
        audit(3, "...and audit counts 8 transfers", Map.of("EUR", 100000L), 8, "");
    }

    // ───────────────────────────── stage 4: concurrency hammer ─────────────────────────────

    record Ack(long id, long from, long to, long amount) {}

    static void stage4() throws Exception {
        start(4, "stage4.db");
        int n = 10;
        long opening = 20000;
        long[] acc = new long[n];
        for (int i = 0; i < n; i++) acc[i] = account("Owner " + i, "EUR", opening);
        account("Dollar 1", "USD", 5000);
        account("Dollar 2", "USD", 5000);
        Map<String, Long> totals = Map.of("EUR", n * opening, "USD", 10000L);

        ConcurrentLinkedQueue<Ack> acks = new ConcurrentLinkedQueue<>();
        ConcurrentLinkedQueue<String> odd = new ConcurrentLinkedQueue<>();
        AtomicInteger refused = new AtomicInteger();
        ConcurrentLinkedQueue<String> badAudits = new ConcurrentLinkedQueue<>();
        AtomicInteger audits = new AtomicInteger();
        AtomicBoolean running = new AtomicBoolean(true);
        Thread auditor = Thread.ofPlatform().start(() -> {
            while (running.get()) {
                Resp r = get("/audit");
                audits.incrementAndGet();
                if (r.status != 200 || !totals.equals(r.totals())) badAudits.add(r.toString());
                sleep(20);
            }
        });
        long t0 = System.nanoTime();
        concurrently(16, t -> {
            Random rnd = new Random(4200 + t);
            for (int i = 0; i < 200; i++) {
                int f = rnd.nextInt(n), to = rnd.nextInt(n - 1);
                if (to >= f) to++;
                long amount = 1 + rnd.nextInt(3000);
                Resp r = transfer("h-" + t + "-" + i, acc[f], acc[to], amount, null);
                if (r.status == 201) acks.add(new Ack(r.longField("id"), acc[f], acc[to], amount));
                else if (r.status == 409 && (P + "insufficient-funds").equals(r.field("type"))) refused.incrementAndGet();
                else odd.add("POST /transfers {\"from\":" + acc[f] + ",\"to\":" + acc[to] + ",\"amount\":" + amount + "} → " + r);
            }
            return null;
        });
        running.set(false);
        auditor.join();
        double secs = (System.nanoTime() - t0) / 1e9;

        check(4, String.format("16 threads × 200 random transfers: every answer is 201 or 409 (%d applied, %d refused, %.1f s)",
                acks.size(), refused.get(), secs), odd.isEmpty(),
            "expected: 201 (applied) or 409 insufficient-funds for each of the 3,200 requests",
            "got:      " + odd.size() + " other answers; the first: " + (odd.isEmpty() ? "" : odd.peek()),
            hintFor(odd.isEmpty() ? "" : odd.peek(), "hint:     every transfer must end as 201 or 409; look at the server output for the failing one."));
        if (stageFailed) return;
        check(4, "every /audit taken during the hammer shows unchanged totals (" + audits.get() + " samples)", badAudits.isEmpty(),
            "expected: {\"totals\":" + jsonMap(totals) + "} in every sample, because transfers move money and never create it",
            "got:      " + badAudits.size() + " bad samples; the first: " + badAudits.peek(),
            "hint:     a sample in the middle of a transfer means the debit and the credit committed separately;\n"
                + "          totals drifting for good means a lost update (read balance, compute, write it back without a transaction).");
        Set<Long> ids = new HashSet<>();
        for (Ack x : acks) ids.add(x.id());
        check(4, "every applied transfer got its own id", ids.size() == acks.size(),
            "expected: " + acks.size() + " different ids", "got:      " + ids.size(), "");
        Map<Long, Long> expected = new LinkedHashMap<>();
        for (long id : acc) expected.put(id, opening);
        for (Ack x : acks) {
            expected.merge(x.from(), -x.amount(), Long::sum);
            expected.merge(x.to(), x.amount(), Long::sum);
        }
        balances(4, "each balance = opening + money in − money out of the 201 answers",
            expected, "hint:     a balance that differs lost an update: two transfers read the same old balance and both wrote.");
        audit(4, "final audit: totals unchanged and transfers = number of 201 answers", totals, acks.size(), "");
    }

    // ───────────────────────────── stage 5: keyset pagination ─────────────────────────────

    static void stage5() throws Exception {
        start(5, "stage5.db");
        long a = account("A", "EUR", 1_000_000), b = account("B", "EUR", 1_000_000),
            c = account("C", "EUR", 1_000_000), d = account("D", "EUR", 1_000_000);
        long[][] pairs = {{a, b}, {b, c}, {c, a}, {a, d}, {d, b}, {c, d}};
        Map<Long, Ack> made = new LinkedHashMap<>();
        AtomicInteger seq = new AtomicInteger();
        for (int i = 0; i < 60; i++) {
            long[] p = pairs[i % pairs.length];
            Resp r = transfer("p-" + seq.incrementAndGet(), p[0], p[1], 1 + i, null);
            if (r.status != 201) {
                check(5, "makes 60 transfers to page through", false, "expected: 201", "got:      " + r, "");
                return;
            }
            made.put(r.longField("id"), new Ack(r.longField("id"), p[0], p[1], 1 + i));
        }

        Resp dflt = get("/transfers");
        List<Map<String, Object>> items = dflt.items();
        long newest = Collections.max(made.keySet());
        check(5, "GET /transfers: 50 items by default, newest first, and a next cursor",
            dflt.status == 200 && items != null && items.size() == 50 && dflt.field("next") != null
                && Long.valueOf(newest).equals(asLong(items.get(0).get("id"))),
            "expected: 200 {\"items\":[50 transfers, the first with id " + newest + "],\"next\":\"<cursor>\"}",
            "got:      " + dflt, "hint:     ORDER BY id DESC LIMIT 50; next is a cursor for the last item when the page is full.");
        if (stageFailed) return;

        // Page through everything while new transfers keep arriving at the front.
        walk(5, "pages of 7 while 3 new transfers arrive after every page: no duplicates, no gaps",
            "/transfers?limit=7", 7, made, null, () -> {
                for (int j = 0; j < 3; j++) {
                    Resp r = transfer("p-" + seq.incrementAndGet(), c, d, 5, null);
                    if (r.status != 201) throw new IllegalStateException("a background transfer failed: " + r);
                }
            });
        if (stageFailed) return;
        Map<Long, Ack> ofA = new LinkedHashMap<>();
        for (Ack x : made.values()) if (x.from() == a || x.to() == a) ofA.put(x.id(), x);
        walk(5, "?account=A&limit=5 while A keeps getting transfers: only A's, no duplicates, no gaps",
            "/transfers?account=" + a + "&limit=5", 5, ofA, a, () -> {
                for (int j = 0; j < 2; j++) {
                    Resp r = transfer("p-" + seq.incrementAndGet(), b, a, 3, null);
                    if (r.status != 201) throw new IllegalStateException("a background transfer failed: " + r);
                }
            });
        if (stageFailed) return;

        String[][] invalid = {
            {"/transfers?limit=0", "limit"}, {"/transfers?limit=101", "limit"}, {"/transfers?limit=abc", "limit"},
            {"/transfers?account=abc", "account"}, {"/transfers?after=not-a-cursor", "after"},
        };
        for (String[] v : invalid) {
            expectProblem(5, "rejects GET " + v[0], "GET " + v[0], get(v[0]), 400, "validation", v[1],
                "hint:     limit is 1..100; account is an account id; after must be a cursor you handed out.");
        }
        expectProblem(5, "an unknown account is 404", "GET /transfers?account=999999", get("/transfers?account=999999"),
            404, "not-found", null, "");
    }

    interface Action { void run() throws Exception; }

    /** Follows next cursors from {@code first}, running {@code between} after every page. */
    static void walk(int stage, String name, String first, int limit, Map<Long, Ack> before, Long account, Action between)
            throws Exception {
        List<Long> seen = new ArrayList<>();
        String path = first;
        int pages = 0;
        while (true) {
            Resp r = get(path);
            List<Map<String, Object>> items = r.items();
            if (r.status != 200 || items == null) {
                check(stage, name, false, "request:  GET " + path + "\nexpected: 200 {\"items\":[...],\"next\":...}", "got:      " + r, "");
                return;
            }
            Object next = r.field("next");
            if (items.size() > limit || (next != null && items.size() < limit)) {
                check(stage, name, false, "request:  GET " + path + "\nexpected: at most " + limit
                        + " items, and a next cursor only when the page is full", "got:      " + items.size() + " items, next=" + next,
                    "hint:     next = cursor of the last item when items.size() == limit, else null.");
                return;
            }
            for (Map<String, Object> it : items) {
                Long id = asLong(it.get("id"));
                if (account != null && !account.equals(asLong(it.get("from"))) && !account.equals(asLong(it.get("to")))) {
                    check(stage, name, false, "expected: only transfers from or to account " + account,
                        "got:      " + it + " on page " + (pages + 1), "hint:     WHERE (from_id = ? OR to_id = ?)");
                    return;
                }
                Ack known = before.get(id);
                if (known != null && (!Long.valueOf(known.amount()).equals(asLong(it.get("amount")))
                        || !Long.valueOf(known.from()).equals(asLong(it.get("from"))))) {
                    check(stage, name, false, "expected: transfer " + id + " as created: " + known, "got:      " + it, "");
                    return;
                }
                seen.add(id);
            }
            pages++;
            if (next == null || pages > 1000) break;
            between.run();
            path = first + "&after=" + URLEncoder.encode(next.toString(), StandardCharsets.UTF_8);
        }
        Set<Long> unique = new HashSet<>(seen);
        List<Long> dups = new ArrayList<>();
        Set<Long> once = new HashSet<>();
        for (Long id : seen) if (!once.add(id)) dups.add(id);
        boolean decreasing = true;
        for (int i = 1; i < seen.size(); i++) if (seen.get(i) >= seen.get(i - 1)) decreasing = false;
        List<Long> missing = new ArrayList<>();
        for (Long id : before.keySet()) if (!unique.contains(id)) missing.add(id);
        Collections.sort(missing);
        String problem = !dups.isEmpty() ? "got:      " + dups.size() + " transfers twice, e.g. ids " + first(dups, 6)
            : !missing.isEmpty() ? "got:      " + missing.size() + " transfers never shown, e.g. ids " + first(missing, 6)
            : !decreasing ? "got:      ids not strictly decreasing: " + first(seen, 20) : null;
        check(stage, name + " (" + pages + " pages)", problem == null,
            "request:  GET " + first + ", then follow next until it is null\n"
                + "expected: every one of the " + before.size() + " older transfers exactly once, ids strictly decreasing",
            problem == null ? "" : problem,
            "hint:     OFFSET counts rows from the newest one, so rows added at the front push old rows onto the next page again.\n"
                + "          A keyset cursor remembers the last id instead: WHERE id < ? ORDER BY id DESC LIMIT ?.");
    }

    // ───────────────────────────── stage 6: crash ─────────────────────────────

    record Sent(String key, long from, long to, long amount) {}

    static void stage6() throws Exception {
        String db = "stage6.db";
        start(6, db);
        int n = 10;
        long opening = 20000;
        long[] acc = new long[n];
        for (int i = 0; i < n; i++) acc[i] = account("Owner " + i, "EUR", opening);
        Map<String, Long> totals = Map.of("EUR", n * opening);

        ConcurrentLinkedQueue<Ack> acks = new ConcurrentLinkedQueue<>();
        ConcurrentLinkedQueue<Sent> unanswered = new ConcurrentLinkedQueue<>();
        ConcurrentLinkedQueue<String> odd = new ConcurrentLinkedQueue<>();
        AtomicBoolean killed = new AtomicBoolean(false);
        Server victim = current;
        Thread killer = Thread.ofPlatform().start(() -> {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            while (acks.size() < 300 && System.nanoTime() < deadline) sleep(5);
            killed.set(true);
            victim.kill9();
        });
        concurrently(16, t -> {
            Random rnd = new Random(600 + t);
            for (int i = 0; i < 1000 && !killed.get(); i++) {
                int f = rnd.nextInt(n), to = rnd.nextInt(n - 1);
                if (to >= f) to++;
                long amount = 1 + rnd.nextInt(3000);
                Sent s = new Sent("crash-" + t + "-" + i, acc[f], acc[to], amount);
                Resp r = transfer(s.key(), s.from(), s.to(), s.amount(), null);
                if (r.status == 201) acks.add(new Ack(r.longField("id"), s.from(), s.to(), s.amount()));
                else if (r.status == -1) unanswered.add(s);
                else if (!(r.status == 409 && (P + "insufficient-funds").equals(r.field("type")))) odd.add(r.toString());
            }
            return null;
        });
        killer.join();
        check(6, "kill -9 in the middle of the load (" + acks.size() + " transfers acknowledged, "
                + unanswered.size() + " requests cut off)", odd.isEmpty() && !acks.isEmpty(),
            "expected: only 201 and 409 answers before the kill", "got:      " + odd.peek(), "");
        if (stageFailed) return;

        start(6, db);   // same database file
        audit(6, "after restart the totals are unchanged (no half transfers)", totals, -1,
            "hint:     a half transfer is a debit without its credit: both updates belong in one transaction.");
        if (stageFailed) return;
        Map<Long, Map<String, Object>> listed = allTransfers(6);
        if (listed == null) return;
        List<Long> lost = new ArrayList<>();
        for (Ack x : acks) {
            Map<String, Object> t = listed.get(x.id());
            if (t == null || !Long.valueOf(x.amount()).equals(asLong(t.get("amount")))) lost.add(x.id());
        }
        check(6, "every acknowledged (201) transfer survived the crash", lost.isEmpty(),
            "expected: all " + acks.size() + " transfers that got a 201 before the kill",
            "got:      " + lost.size() + " missing, e.g. ids " + first(lost, 6),
            "hint:     answer 201 only after COMMIT has returned; keep synchronous=FULL in WAL mode.");
        Map<Long, Long> fromList = new LinkedHashMap<>();
        for (long id : acc) fromList.put(id, opening);
        for (Map<String, Object> t : listed.values()) {
            fromList.merge(asLong(t.get("from")), -asLong(t.get("amount")), Long::sum);
            fromList.merge(asLong(t.get("to")), asLong(t.get("amount")), Long::sum);
        }
        balances(6, "every balance matches the transfers the server lists (" + listed.size() + " transfers)", fromList,
            "hint:     a balance that changed without a transfer row (or the reverse) means they were written separately.");
        if (stageFailed) return;

        Set<Long> ids = new HashSet<>();
        for (Ack x : acks) ids.add(x.id());
        List<String> bad = new ArrayList<>();
        int replayed = 0;
        for (Sent s : unanswered) {
            Resp r = transfer(s.key(), s.from(), s.to(), s.amount(), null);
            if (r.status == 201) {
                if (listed.containsKey(r.longField("id"))) replayed++;
                ids.add(r.longField("id"));
            } else if (!(r.status == 409 && (P + "insufficient-funds").equals(r.field("type")))) {
                bad.add(s.key() + " → " + r);
            }
        }
        check(6, "retrying the " + unanswered.size() + " cut-off requests with their keys is safe (" + replayed
                + " were already committed and replayed)", bad.isEmpty(),
            "expected: 201 (replayed or applied now) or 409 insufficient-funds", "got:      " + (bad.isEmpty() ? "" : bad.get(0)), "");
        Resp au = get("/audit");
        Long count = au.longFieldIn("transfers");
        check(6, "one transfer per key: audit counts exactly the transfers the client was told about",
            count != null && count == ids.size() && totals.equals(au.totals()),
            "expected: {\"totals\":" + jsonMap(totals) + ",\"transfers\":" + ids.size() + "}", "got:      " + au,
            "hint:     a retried key that made a second transfer means the key wasn't stored with the first one.");
    }

    static Map<Long, Map<String, Object>> allTransfers(int stage) {
        Map<Long, Map<String, Object>> out = new LinkedHashMap<>();
        String path = "/transfers?limit=100";
        for (int pages = 0; pages < 10000; pages++) {
            Resp r = get(path);
            if (r.status != 200 || r.items() == null) {
                check(stage, "lists all transfers after the restart", false, "request:  GET " + path + "\nexpected: 200", "got:      " + r, "");
                return null;
            }
            for (Map<String, Object> t : r.items()) out.put(asLong(t.get("id")), t);
            Object next = r.field("next");
            if (next == null) return out;
            path = "/transfers?limit=100&after=" + URLEncoder.encode(next.toString(), StandardCharsets.UTF_8);
        }
        return out;
    }

    // ───────────────────────────── stage 7: migrations ─────────────────────────────

    static void stage7() throws Exception {
        String db = "stage7.db";
        start(7, db);
        List<String> want = List.of("001_init", "002_add_transfer_memo");
        health(7, "a fresh database is migrated to version 2", want);
        long a = account("Ada", "EUR", 5000), b = account("Bob", "EUR", 0);
        Resp t = transfer("m-1", a, b, 1234, "\"first rent\"");
        check(7, "the memo column from 002 is in use", t.status == 201 && "first rent".equals(t.field("memo")),
            "expected: 201 with \"memo\":\"first rent\"", "got:      " + t, "");
        for (int run = 2; run <= 3; run++) {
            current.stop();
            start(7, db);
            health(7, "start " + run + " on the same database: migrations not applied again", want);
            balances(7, "start " + run + ": the data is still there (A=3766, B=1234)", Map.of(a, 3766L, b, 1234L), "");
            Resp list = get("/transfers?account=" + a);
            List<Map<String, Object>> items = list.items();
            check(7, "start " + run + ": the transfer kept its memo",
                items != null && items.size() == 1 && "first rent".equals(items.get(0).get("memo")),
                "expected: one transfer with \"memo\":\"first rent\"", "got:      " + list, "");
            if (stageFailed) return;
        }
    }

    static void health(int stage, String name, List<String> want) {
        Resp h = get("/health");
        check(stage, name, h.status == 200 && Long.valueOf(want.size()).equals(h.longField("schemaVersion"))
                && want.equals(h.field("migrations")),
            "expected: {\"status\":\"ok\",\"schemaVersion\":" + want.size() + ",\"migrations\":" + quote(want) + "}",
            "got:      " + h, "hint:     /health lists the rows of schema_version in order; each migration appears once.");
    }

    // ───────────────────────────── helpers: the ledger ─────────────────────────────

    static long account(String owner, String currency, long opening) {
        String body = "{\"owner\":\"" + owner + "\",\"currency\":\"" + currency + "\",\"openingBalance\":" + opening + "}";
        Resp r = post("/accounts", body);
        if (r.status != 201 || r.longField("id") == null) {
            check(currentStage, "creates the accounts this stage needs", false, "request:  POST /accounts " + body
                + "\nexpected: 201 with an id", "got:      " + r, "hint:     stage 1 must pass first.");
            throw new StageAbort();
        }
        return r.longField("id");
    }

    static Resp transfer(String key, long from, long to, long amount, String memoJson) {
        String body = "{\"from\":" + from + ",\"to\":" + to + ",\"amount\":" + amount
            + (memoJson == null ? "" : ",\"memo\":" + memoJson) + "}";
        return post("/transfers", body, key);
    }

    static void balances(int stage, String name, Map<Long, Long> expected, String hint) {
        List<String> wrong = new ArrayList<>();
        for (var e : expected.entrySet()) {
            Resp r = get("/accounts/" + e.getKey());
            Long got = r.longField("balance");
            if (!e.getValue().equals(got)) wrong.add("account " + e.getKey() + ": expected " + e.getValue() + ", got "
                + (got == null ? r.toString() : got));
        }
        String want = expected.size() <= 4 ? "expected: balances " + expected.toString().replace("=", ": ")
            : "expected: all " + expected.size() + " balances to match";
        check(stage, name, wrong.isEmpty(), want,
            "got:      " + String.join("; ", wrong.subList(0, Math.min(4, wrong.size())))
                + (wrong.size() > 4 ? " (and " + (wrong.size() - 4) + " more)" : ""), hint);
    }

    /** Checks GET /audit; {@code transfers} < 0 means "don't check the count". */
    static void audit(int stage, String name, Map<String, Long> totals, long transfers, String hint) {
        Resp r = get("/audit");
        Long count = r.longFieldIn("transfers");
        boolean ok = r.status == 200 && totals.equals(r.totals()) && (transfers < 0 || Long.valueOf(transfers).equals(count));
        check(stage, name, ok, "expected: 200 {\"totals\":" + jsonMap(totals) + (transfers < 0 ? "" : ",\"transfers\":" + transfers) + "}",
            "got:      " + r, hint);
    }

    /** A hint that matches the error a 500 answer reports, or {@code fallback}. */
    static String hintFor(String body, String fallback) {
        if (body.contains("SQLITE_BUSY")) {
            return "hint:     SQLITE_BUSY: two transactions fought over the write lock. A DEFERRED transaction that reads first\n"
                + "          can't become a writer while another one writes, and waiting doesn't help (L36). Start every write\n"
                + "          with BEGIN IMMEDIATE (jdbc:sqlite:file?transaction_mode=IMMEDIATE) and keep a busy timeout.";
        }
        if (body.contains("idempotency_keys")) {
            return "hint:     two requests both missed the key and then both tried to store it. The lookup, the transfer and\n"
                + "          storing the key must be ONE write transaction, so the second request waits and then finds the key.";
        }
        if (body.contains("CHECK constraint")) {
            return "hint:     the database refused a negative balance: the funds check used a balance that was already stale.\n"
                + "          Read, check and write inside one write transaction, or debit with UPDATE ... WHERE balance >= ?.";
        }
        return fallback;
    }

    static void expectProblem(int stage, String name, String request, Resp r, int status, String code, String field, String hint) {
        boolean ok = r.status == status && r.isObject() && (P + code).equals(r.field("type"))
            && Long.valueOf(status).equals(r.longField("status"))
            && r.header("content-type").startsWith("application/problem+json")
            && (field == null || field.equals(r.field("field")));
        if (ok && status == 405) ok = !r.header("allow").isEmpty();
        check(stage, name, ok, "request:  " + request + "\nexpected: " + status + " application/problem+json {\"type\":\"" + P + code
                + "\",\"status\":" + status + (field == null ? "" : ",\"field\":\"" + field + "\"") + ", ...}"
                + (status == 405 ? " and an Allow header" : ""),
            "got:      " + r + (r.status > 0 ? " (Content-Type: " + r.header("content-type") + ")" : ""), hint);
    }

    // ───────────────────────────── helpers: the server process ─────────────────────────────

    static int currentStage;

    static final class StageAbort extends RuntimeException {}

    static final class Server {
        final Process process;
        final int port;
        final Path log;

        Server(Process process, int port, Path log) {
            this.process = process;
            this.port = port;
            this.log = log;
        }

        void stop() {
            if (!process.isAlive()) return;
            process.destroy();                                       // SIGTERM
            try {
                if (!process.waitFor(15, TimeUnit.SECONDS)) kill9();
            } catch (InterruptedException e) {
                kill9();
            }
        }

        void kill9() {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly();                               // SIGKILL
            try {
                process.waitFor(15, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) { }
        }

        String logTail() {
            try {
                List<String> lines = Files.readAllLines(log);
                return String.join("\n          ", lines.subList(Math.max(0, lines.size() - 12), lines.size()));
            } catch (IOException e) {
                return "(no output)";
            }
        }
    }

    static int starts = 0;

    static void start(int stage, String dbName) throws Exception {
        // A free port can be taken between our check and the server's bind (the HTTP client's own
        // connections use the same port range), so a server that dies with "Address already in use"
        // is simply started again on another port.
        for (int attempt = 1; ; attempt++) {
            if (startOnce(stage, dbName, attempt < 5)) return;
        }
    }

    /** Returns false only when the server lost a race for its port and should be started again. */
    static boolean startOnce(int stage, String dbName, boolean mayRetry) throws Exception {
        currentStage = stage;
        int port;
        try (ServerSocket s = new ServerSocket(0)) {
            port = s.getLocalPort();
        }
        Path log = dir.resolve("server-" + (++starts) + "-stage" + stage + ".log");
        Path db = dir.resolve(dbName);
        boolean existed = Files.exists(db);
        Process p = new ProcessBuilder(launcher.toString(), "--port", Integer.toString(port), "--db", db.toString())
            .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        current = new Server(p, port, log);
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(40);
        String cmd = "ledger --port " + port + " --db " + db;
        while (System.nanoTime() < deadline) {
            if (!p.isAlive()) {
                if (mayRetry && Files.readString(log).contains("Address already in use")) return false;
                fail(stage, "starts the server: " + cmd, "the server exited with code " + p.exitValue() + " before answering GET /health",
                    "output:   " + current.logTail() + "\n"
                        + (existed
                            ? "hint:     it started fine on a fresh database but not on this existing one. Did a migration run twice?\n"
                                + "          Read schema_version and apply only the migrations with a higher number."
                            : "hint:     main must parse --port and --db, run the migrations, and start the HTTP server on 127.0.0.1:<port>."));
                throw new StageAbort();
            }
            Resp r = getQuiet("/health");
            if (r.status == 200) return true;
            sleep(100);
        }
        fail(stage, "starts the server: " + cmd, "no 200 from GET /health within 40 s", "output:   " + current.logTail()
            + "\nhint:     bind to 127.0.0.1 on the --port you were given, and answer GET /health.");
        current.kill9();
        throw new StageAbort();
    }

    // ───────────────────────────── helpers: HTTP and JSON ─────────────────────────────

    static final class Resp {
        final int status;
        final String body;
        final Object json;
        final Map<String, String> headers;

        Resp(int status, String body, Map<String, String> headers) {
            this.status = status;
            this.body = body;
            this.headers = headers;
            Object parsed;
            try {
                parsed = status > 0 && body != null && !body.isBlank() ? new Json(body).parse() : null;
            } catch (RuntimeException e) {
                parsed = null;
            }
            this.json = parsed;
        }

        boolean isObject() { return json instanceof Map; }
        Object field(String name) { return json instanceof Map<?, ?> m ? m.get(name) : null; }
        Long longField(String name) { return asLong(field(name)); }
        Long longFieldIn(String name) { return longField(name); }
        String header(String name) { return headers.getOrDefault(name, ""); }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items() {
            Object items = field("items");
            if (!(items instanceof List<?> l)) return null;
            for (Object o : l) if (!(o instanceof Map)) return null;
            return (List<Map<String, Object>>) items;
        }

        Map<String, Long> totals() {
            if (!(field("totals") instanceof Map<?, ?> m)) return null;
            Map<String, Long> out = new HashMap<>();
            for (var e : m.entrySet()) out.put(String.valueOf(e.getKey()), asLong(e.getValue()));
            return out;
        }

        @Override public String toString() {
            if (status == -1) return "no answer (" + body + ")";
            return status + " " + abbreviate(body == null ? "" : body);
        }
    }

    static Resp get(String path) { return call("GET", path, null, Map.of()); }

    static Resp getQuiet(String path) { return call("GET", path, null, Map.of(), Duration.ofSeconds(2)); }

    static Resp post(String path, String body) { return call("POST", path, body, Map.of()); }

    static Resp post(String path, String body, String key) { return call("POST", path, body, Map.of("Idempotency-Key", key)); }

    static Resp call(String method, String path, String body, Map<String, String> headers) {
        return call(method, path, body, headers, Duration.ofSeconds(60));
    }

    static Resp call(String method, String path, String body, Map<String, String> headers, Duration timeout) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + current.port + path))
                .timeout(timeout)
                .method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
            if (body != null) b.header("Content-Type", "application/json");
            headers.forEach(b::header);
            HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
            Map<String, String> h = new HashMap<>();
            r.headers().map().forEach((k, v) -> h.put(k.toLowerCase(), String.join(",", v)));
            return new Resp(r.statusCode(), r.body(), h);
        } catch (IOException e) {
            return new Resp(-1, e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()), Map.of());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return new Resp(-1, "interrupted", Map.of());
        }
    }

    interface Task<T> { T run(int i) throws Exception; }

    /** Runs {@code n} copies of {@code task} on n threads released at the same moment; returns their results. */
    static <T> List<T> concurrently(int n, Task<T> task) throws Exception {
        CountDownLatch go = new CountDownLatch(1);
        List<T> results = Collections.synchronizedList(new ArrayList<>());
        List<Thread> threads = new ArrayList<>();
        ConcurrentLinkedQueue<Throwable> errors = new ConcurrentLinkedQueue<>();
        for (int i = 0; i < n; i++) {
            int id = i;
            threads.add(Thread.ofPlatform().start(() -> {
                try {
                    go.await();
                    results.add(task.run(id));
                } catch (Throwable t) {
                    errors.add(t);
                }
            }));
        }
        go.countDown();
        for (Thread t : threads) t.join();
        if (!errors.isEmpty()) throw new IllegalStateException(errors.peek());
        return results;
    }

    static Long asLong(Object o) {
        if (o instanceof Long l) return l;
        return null;
    }

    /** A small JSON parser: objects → LinkedHashMap, arrays → List, integers → Long (BigInteger if huge),
     *  other numbers → BigDecimal. Integers and decimals stay apart, so 12.5 never sneaks in as a whole number. */
    static final class Json {
        final String s;
        int i = 0;

        Json(String s) { this.s = s; }

        Object parse() {
            Object v = value();
            ws();
            if (i != s.length()) throw new IllegalArgumentException("trailing data");
            return v;
        }

        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }

        Object value() {
            ws();
            if (i >= s.length()) throw new IllegalArgumentException("end of input");
            char c = s.charAt(i);
            if (c == '{') {
                i++;
                Map<String, Object> m = new LinkedHashMap<>();
                ws();
                if (s.charAt(i) == '}') { i++; return m; }
                while (true) {
                    ws();
                    String k = string();
                    ws();
                    expect(':');
                    m.put(k, value());
                    ws();
                    if (s.charAt(i) == ',') { i++; continue; }
                    expect('}');
                    return m;
                }
            }
            if (c == '[') {
                i++;
                List<Object> l = new ArrayList<>();
                ws();
                if (s.charAt(i) == ']') { i++; return l; }
                while (true) {
                    l.add(value());
                    ws();
                    if (s.charAt(i) == ',') { i++; continue; }
                    expect(']');
                    return l;
                }
            }
            if (c == '"') return string();
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            if (s.startsWith("null", i)) { i += 4; return null; }
            int start = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            String num = s.substring(start, i);
            if (num.isEmpty()) throw new IllegalArgumentException("unexpected " + c);
            if (num.matches("-?[0-9]+")) {
                BigInteger bi = new BigInteger(num);
                return bi.bitLength() < 64 ? (Object) bi.longValue() : bi;
            }
            return new BigDecimal(num);
        }

        String string() {
            expect('"');
            StringBuilder b = new StringBuilder();
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\') {
                    char e = s.charAt(i++);
                    switch (e) {
                        case 'n' -> b.append('\n');
                        case 't' -> b.append('\t');
                        case 'r' -> b.append('\r');
                        case 'b' -> b.append('\b');
                        case 'f' -> b.append('\f');
                        case 'u' -> { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                        default -> b.append(e);
                    }
                } else {
                    b.append(c);
                }
            }
            i++;
            return b.toString();
        }

        void expect(char c) {
            if (i >= s.length() || s.charAt(i) != c) throw new IllegalArgumentException("expected " + c);
            i++;
        }
    }

    // ───────────────────────────── helpers: output ─────────────────────────────

    static void check(int stage, String name, boolean ok, String expected, String got, String hint) {
        if (ok) pass(stage, name);
        else fail(stage, name, expected + "\n" + got, hint);
    }

    static void pass(int stage, String name) {
        passed++;
        System.out.println("PASS stage " + stage + " · " + name);
    }

    static void fail(int stage, String name, String problem, String context) {
        failed++;
        stageFailed = true;
        System.out.println("FAIL stage " + stage + " · " + name);
        for (String l : problem.split("\n")) System.out.println("    " + l);
        if (!context.isEmpty()) for (String l : context.split("\n")) System.out.println("    " + l);
    }

    static String abbreviate(String s) {
        s = s.replace("\n", " ");
        return s.length() <= 220 ? s : s.substring(0, 200) + "… (" + s.length() + " chars)";
    }

    static String first(List<Long> l, int n) {
        return l.subList(0, Math.min(n, l.size())).toString() + (l.size() > n ? " …" : "");
    }

    static String jsonMap(Map<String, Long> m) {
        StringBuilder b = new StringBuilder("{");
        new java.util.TreeMap<>(m).forEach((k, v) -> b.append(b.length() > 1 ? "," : "").append('"').append(k).append("\":").append(v));
        return b.append('}').toString();
    }

    static String quote(List<String> l) {
        return l.stream().map(x -> "\"" + x + "\"").toList().toString().replace(" ", "");
    }

    static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
