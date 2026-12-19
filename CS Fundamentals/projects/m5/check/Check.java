// M5 · Chat Server: the black-box checker.
//
//   java check/Check.java <path-to-launcher> [--stage N]
//
// It starts your server (build/install/chat/bin/chat from ./gradlew installDist) on free ports with
// a users file it writes into a temp directory, then talks to it like real clients would: HTTP for
// /login and the SSE stream, raw TCP frames for the chat protocol. Stages 1..N run in order and it
// stops after the first stage with a FAIL. Every server it starts is stopped, even on Ctrl+C.
// Timing bounds are generous on purpose: a correct server passes every time.

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Check {
    static final int STAGES = 7;
    static final String[] STAGE_NAMES = {
        "", "HTTP login and TCP AUTH", "rooms and broadcast order", "50 clients, one order per room",
        "a slow client can't slow the others", "fragmented frames, malformed input, limits, idle timeout",
        "the room as a Server-Sent Events stream", "graceful shutdown on SIGTERM"
    };
    static final String EOF = "<connection closed>";
    static final String RESET = "<connection reset>";

    static Path launcher;
    static Path dir;
    static Path usersFile;
    static int passed = 0, failed = 0;
    static boolean stageFailed = false;
    static final List<Server> servers = new CopyOnWriteArrayList<>();
    static final List<Socket> sockets = new CopyOnWriteArrayList<>();
    static Server main;      // the long-lived server for stages 1-6
    static Server quick;     // --token-ttl 1 --idle-timeout 2, started on first use
    static final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: java check/Check.java <path-to-launcher> [--stage N]");
            System.out.println("  e.g. java check/Check.java build/install/chat/bin/chat --stage 1");
            System.exit(2);
        }
        launcher = Path.of(args[0]).toAbsolutePath();
        int upTo = STAGES;
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--stage") && i + 1 < args.length) upTo = Integer.parseInt(args[++i]);
        }
        upTo = Math.max(1, Math.min(STAGES, upTo));
        Runtime.getRuntime().addShutdownHook(new Thread(Check::stopEverything));

        if (!Files.isExecutable(launcher)) {
            fail(1, "finds the launcher", "no executable file at " + launcher,
                "hint:     run ./gradlew installDist first; the launcher is build/install/chat/bin/chat "
                    + "(application { applicationName = \"chat\" } in build.gradle.kts).");
            summary(1);
            return;
        }
        dir = Files.createTempDirectory("m5check");
        usersFile = dir.resolve("users.txt");
        writeUsers();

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
            } catch (Abort a) {
                // already reported
            } catch (Exception e) {
                fail(stage, "runs without the checker hitting an error", "the checker got " + e,
                    "hint:     this usually means the server stopped answering; look at its stderr below.\n"
                        + serverErr());
            }
            closeClients();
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
        stopEverything();
        System.out.println();
        System.out.println(passed + " passed, " + failed + " failed (stages 1.." + stage + ")");
        System.out.flush();
        Runtime.getRuntime().halt(failed == 0 ? 0 : 1);   // halt: don't wait for stuck client threads
    }

    // ───────────────────────────── users ─────────────────────────────

    static final String[] STAGE_USERS = {
        "alice", "bob", "carol", "dave", "erin", "frank", "grace", "slowpoke", "fast1", "fast2", "talker",
        "watcher", "sse1", "sse2", "t1", "t2", "t3"
    };

    static String password(String user) { return "pw-" + user + "-7"; }

    /** carol gets the real 600,000 iterations (the count is read per line); the rest 1,000 to keep runs fast. */
    static void writeUsers() throws Exception {
        var sb = new StringBuilder("# written by the M5 checker\n");
        var rng = new SecureRandom();
        List<String> all = new ArrayList<>(List.of(STAGE_USERS));
        for (int i = 1; i <= 50; i++) all.add(String.format("u%02d", i));
        for (String u : all) {
            int iterations = u.equals("carol") ? 600_000 : 1000;
            byte[] salt = new byte[16];
            rng.nextBytes(salt);
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(password(u).toCharArray(), salt, iterations, 256)).getEncoded();
            sb.append(u).append(':').append(iterations).append(':')
                .append(Base64.getEncoder().encodeToString(salt)).append(':')
                .append(Base64.getEncoder().encodeToString(hash)).append('\n');
        }
        Files.writeString(usersFile, sb.toString());
    }

    // ───────────────────────────── stage 1 ─────────────────────────────

    static void stage1() throws Exception {
        String name = "starts and prints 'ready tcp=<port> http=<port>'";
        // --max-queue 2048: stage 3 sends each member about 1,270 frames in one burst, which must never
        // count as "too slow" just because a writer thread was scheduled late on a busy machine.
        String cmd = "chat --tcp-port 0 --http-port 0 --users users.txt --max-queue 2048";
        main = Server.start(List.of("--tcp-port", "0", "--http-port", "0", "--users", usersFile.toString(), "--max-queue", "2048"));
        if (main.tcpPort < 0) {
            fail(1, name, "ran:      " + cmd + "\nexpected: a line 'ready tcp=<port> http=<port>' on stdout within 30 s\n"
                + "got:      " + main.describeNoReady(),
                "hint:     milestone 1 starts here: load the users file, start the HTTP server, bind the TCP\n"
                    + "          listener (port 0 = any free port), then print the ready line with the real ports.\n"
                    + main.errTail());
            throw new Abort();
        }
        pass(1, name);

        usageCheck("exits with 2 when --users is missing", List.of("--tcp-port", "0", "--http-port", "0"));
        usageCheck("exits with 2 when the users file can't be read",
            List.of("--tcp-port", "0", "--http-port", "0", "--users", dir.resolve("missing.txt").toString()));

        // POST /login
        String body = "{\"user\":\"alice\",\"password\":\"" + password("alice") + "\"}";
        Resp r = post(main, "/login", body);
        String token = jsonString(r.body, "token");
        if (r.status != 200 || token == null || !r.contentType().contains("application/json")) {
            fail(1, "POST /login with the right password returns 200 and a token",
                "sent:     POST /login " + body + "\nexpected: 200, Content-Type: application/json, {\"token\":\"…\",\"expires_in\":3600}\n"
                    + "got:      " + r, "hint:     check the PBKDF2 parameters come from the users file line.\n" + main.errTail());
            throw new Abort();
        }
        pass(1, "POST /login with the right password returns 200 and a token");
        String[] parts = token.split("\\.");
        String header = parts.length == 3 ? b64d(parts[0]) : "";
        String payload = parts.length == 3 ? b64d(parts[1]) : "";
        if (parts.length != 3 || !header.replace(" ", "").contains("\"alg\":\"HS256\"")
            || !payload.replace(" ", "").contains("\"sub\":\"alice\"") || !payload.contains("\"exp\"")
            || !r.body.replace(" ", "").contains("\"expires_in\":3600")) {
            fail(1, "the token is an HS256 JWT with sub and exp, and expires_in is 3600",
                "expected: header {\"alg\":\"HS256\",…}, payload {\"sub\":\"alice\",\"exp\":<seconds>}, body has \"expires_in\":3600\n"
                    + "got:      body " + r.body + "\n          header " + header + "\n          payload " + payload,
                "hint:     base64url (no padding) of the JSON header and payload, joined by dots, then the signature.");
        } else pass(1, "the token is an HS256 JWT with sub and exp, and expires_in is 3600");

        expectHttp(1, "a wrong password gets 401 invalid_credentials",
            post(main, "/login", "{\"user\":\"alice\",\"password\":\"nope\"}"), 401, "invalid_credentials",
            "POST /login {\"user\":\"alice\",\"password\":\"nope\"}", "");
        expectHttp(1, "an unknown user gets the same 401 invalid_credentials",
            post(main, "/login", "{\"user\":\"mallory\",\"password\":\"x\"}"), 401, "invalid_credentials",
            "POST /login {\"user\":\"mallory\",\"password\":\"x\"}", "hint:     never tell an attacker which names exist (L55).");
        expectHttp(1, "carol (600,000 iterations in her line) can log in",
            post(main, "/login", "{\"user\":\"carol\",\"password\":\"" + password("carol") + "\"}"), 200, "token",
            "POST /login for carol", "hint:     read the iteration count from each line, don't hard-code it.");
        expectHttp(1, "malformed JSON gets 400 bad_request", post(main, "/login", "{\"user\":"), 400, "bad_request",
            "POST /login {\"user\":", "");
        expectHttp(1, "a missing password gets 400 bad_request", post(main, "/login", "{\"user\":\"alice\"}"), 400,
            "bad_request", "POST /login {\"user\":\"alice\"}", "");
        Resp g = get(main, "/login", null);
        if (g.status != 405) fail(1, "GET /login gets 405", "expected: 405 Method Not Allowed\ngot:      " + g, "");
        else pass(1, "GET /login gets 405");

        // TCP AUTH
        Client c = Client.open(main);
        expect(1, "commands before AUTH get ERR 401 not_authenticated", c, "WHO lobby", "ERR 401 not_authenticated");
        expect(1, "a garbage token gets ERR 401 bad_token", c, "AUTH not.a.token", "ERR 401 bad_token");
        String forged = parts[0] + "." + b64e(payload.replace("alice", "bob")) + "." + parts[2];
        expect(1, "a token whose payload was edited (sub alice -> bob) gets ERR 401 bad_token", c, "AUTH " + forged,
            List.of("ERR 401 bad_token"), "hint:     recompute the HMAC over header.payload and compare it with "
                + "MessageDigest.isEqual before trusting anything inside.");
        String none = b64e("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + parts[1] + ".";
        expect(1, "an unsigned alg:none token gets ERR 401 bad_token", c, "AUTH " + none, List.of("ERR 401 bad_token"),
            "hint:     L55's pitfall: never let the token choose its own algorithm.");
        expect(1, "AUTH with the login token answers OK alice", c, "AUTH " + token, "OK alice");
        expect(1, "a second AUTH gets ERR 409 already_authenticated", c, "AUTH " + token, "ERR 409 already_authenticated");
        Client c2 = Client.open(main);
        expect(1, "the same user on a second connection gets ERR 409 already_connected", c2, "AUTH " + token,
            "ERR 409 already_connected");

        // expiry, on a server whose tokens live one second
        Server q = quick();
        String shortToken = login(q, "bob");
        Thread.sleep(2500);
        Client c3 = Client.open(q);
        expect(1, "an expired token gets ERR 401 token_expired (server run with --token-ttl 1, waited 2.5 s)", c3,
            "AUTH " + shortToken, List.of("ERR 401 token_expired"),
            "hint:     compare exp with the current time (in seconds) after the signature checks out.");
    }

    static void usageCheck(String name, List<String> args) throws Exception {
        var p = new ProcessBuilder(cmdline(args)).redirectErrorStream(false).start();
        p.getOutputStream().close();
        byte[][] out = new byte[2][];
        Thread t1 = Thread.ofPlatform().start(() -> { try { out[0] = p.getInputStream().readAllBytes(); } catch (IOException e) { out[0] = new byte[0]; } });
        Thread t2 = Thread.ofPlatform().start(() -> { try { out[1] = p.getErrorStream().readAllBytes(); } catch (IOException e) { out[1] = new byte[0]; } });
        boolean done = p.waitFor(30, TimeUnit.SECONDS);
        if (!done) {
            p.toHandle().descendants().forEach(ProcessHandle::destroyForcibly);
            p.destroyForcibly();
            fail(1, name, "ran:      chat " + String.join(" ", args).replace(dir.toString(), "<tmp>")
                + "\nexpected: exit code 2 and an 'error: …' line on stderr\ngot:      still running after 30 s", "");
            return;
        }
        t1.join(2000);
        t2.join(2000);
        String err = out[1] == null ? "" : new String(out[1], StandardCharsets.UTF_8).trim();
        if (p.exitValue() != 2 || !err.startsWith("error:")) {
            fail(1, name, "ran:      chat " + String.join(" ", args).replace(dir.toString(), "<tmp>")
                + "\nexpected: exit code 2, stderr starting with 'error:'\ngot:      exit code " + p.exitValue()
                + ", stderr: " + abbreviate(err.isEmpty() ? "(empty)" : err.lines().findFirst().orElse(""), 160), "");
        } else pass(1, name);
    }

    // ───────────────────────────── stage 2 ─────────────────────────────

    static void stage2() throws Exception {
        Client alice = Client.authed(main, "alice");
        Client bob = Client.authed(main, "bob");
        Client carol = Client.authed(main, "carol");
        expect(2, "JOIN answers OK, then JOINED goes to the room (the joiner included)", alice, "JOIN lobby",
            "OK", "JOINED lobby alice");
        expect(2, "a second member's JOIN", bob, "JOIN lobby", "OK", "JOINED lobby bob");
        expectFrames(2, "existing members see JOINED for the newcomer", alice, "(bob sent JOIN lobby)", List.of("JOINED lobby bob"), "");
        expect(2, "JOIN twice gets ERR 409 already_member", alice, "JOIN lobby", "ERR 409 already_member");
        expect(2, "WHO lists the members, sorted", carol, "WHO lobby", "OK alice bob");
        expect(2, "WHO for an unknown room is just OK", carol, "WHO nowhere", "OK");
        expect(2, "MSG answers OK, then the message goes to every member (the sender too)", alice,
            "MSG lobby hello, world", "OK", "MSG lobby alice hello, world");
        expectFrames(2, "the other member gets the message", bob, "(alice sent MSG lobby hello, world)",
            List.of("MSG lobby alice hello, world"), "");
        expect(2, "MSG to a room you haven't joined gets ERR 403 not_member", carol, "MSG lobby hi", "ERR 403 not_member");
        expect(2, "LEAVE a room you're not in gets ERR 403 not_member", carol, "LEAVE lobby", "ERR 403 not_member");

        // the same order for everyone: two senders pipeline 50 messages each, three members watch
        expect(2, "a third member joins", carol, "JOIN lobby", "OK", "JOINED lobby carol");
        expectFrames(2, "JOINED reaches the others", alice, "", List.of("JOINED lobby carol"), "");
        expectFrames(2, "JOINED reaches the others", bob, "", List.of("JOINED lobby carol"), "");
        var go = new CountDownLatch(1);
        Thread ta = Thread.ofPlatform().start(() -> { await(go); for (int i = 1; i <= 50; i++) alice.send("MSG lobby a" + i); });
        Thread tb = Thread.ofPlatform().start(() -> { await(go); for (int i = 1; i <= 50; i++) bob.send("MSG lobby b" + i); });
        go.countDown();
        ta.join(10_000);
        tb.join(10_000);
        Map<String, List<String>> seen = new HashMap<>();
        for (Client c : List.of(alice, bob, carol)) {
            List<String> msgs = c.collectMsgs("lobby", 100, c == carol ? 0 : 50, 20_000);
            if (msgs == null) {
                fail(2, "100 pipelined messages from 2 senders reach all 3 members", c.user + " got " + c.lastCollect,
                    "hint:     every MSG gets exactly one OK, and every member gets every message.");
                return;
            }
            seen.put(c.user, msgs);
        }
        String order = sameOrder(seen);
        if (order != null) fail(2, "all members see the 100 messages in one order (per-room total order)", order,
            "hint:     deliver a room's events from one place, under the room's lock, into each member's queue;\n"
                + "          don't hand each recipient its own thread or task.");
        else pass(2, "all members see the 100 messages in one order (per-room total order)");
        String fifo = fifo(seen.get("carol"), List.of("a", "b"));
        if (fifo != null) fail(2, "each sender's messages arrive in the order sent", fifo, "");
        else pass(2, "each sender's messages arrive in the order sent");

        expect(2, "LEAVE answers OK", bob, "LEAVE lobby", "OK");
        expectFrames(2, "the others see LEFT", alice, "(bob sent LEAVE lobby)", List.of("LEFT lobby bob"), "");
        expectFrames(2, "the others see LEFT", carol, "(bob sent LEAVE lobby)", List.of("LEFT lobby bob"), "");
        expect(2, "after LEAVE", alice, "MSG lobby bob is gone", "OK", "MSG lobby alice bob is gone");
        expectFrames(2, "after LEAVE", carol, "", List.of("MSG lobby alice bob is gone"), "");
        expect(2, "someone who left gets no more of the room's messages", bob, "WHO lobby", List.of("OK alice carol"),
            "hint:     the frame before the WHO reply should not be a lobby MSG.");
        expect(2, "QUIT answers OK and closes the connection", carol, "QUIT", "OK", EOF);
        expectFrames(2, "QUIT means LEFT for the remaining members", alice, "(carol sent QUIT)", List.of("LEFT lobby carol"), "");
        expect(2, "bob rejoins", bob, "JOIN lobby", "OK", "JOINED lobby bob");
        expectFrames(2, "bob rejoins", alice, "", List.of("JOINED lobby bob"), "");
        alice.close();
        expectFrames(2, "a client that just disconnects (no QUIT) leaves its rooms", bob, "(alice closed her socket)",
            List.of("LEFT lobby alice"), "hint:     clean up when the read loop ends, however it ends.");
    }

    // ───────────────────────────── stage 3 ─────────────────────────────

    static void stage3() throws Exception {
        int n = 50, perClient = 20, sidePer = 10;
        List<Client> clients = new ArrayList<>();
        long t0 = System.nanoTime();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(10);
        List<java.util.concurrent.Future<Client>> fs = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            String u = String.format("u%02d", i);
            fs.add(pool.submit(() -> Client.authed(main, u)));
        }
        for (var f : fs) clients.add(f.get(60, TimeUnit.SECONDS));
        pool.shutdown();
        for (int i = 0; i < n; i++) {
            clients.get(i).send("JOIN load");
            if (i % 2 == 1) clients.get(i).send("JOIN side");
        }
        Client watcher = Client.authed(main, "watcher");
        if (!waitWho(watcher, "load", n, 20_000) || !waitWho(watcher, "side", n / 2, 20_000)) {
            fail(3, "50 clients log in, connect and join", "WHO load / WHO side never listed 50 / 25 members within 20 s; last: "
                + watcher.lastCollect, "hint:     the accept loop must hand each client to its own (virtual) thread.");
            return;
        }
        pass(3, "50 clients log in, connect and join (" + (System.nanoTime() - t0) / 1_000_000 + " ms)");
        var go = new CountDownLatch(1);
        List<Thread> senders = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Client c = clients.get(i);
            boolean side = i % 2 == 1;
            senders.add(Thread.ofPlatform().start(() -> {
                await(go);
                for (int k = 1; k <= perClient; k++) {
                    c.send("MSG load " + c.user + "-" + k);
                    if (side && k <= sidePer) c.send("MSG side " + c.user + "-" + k);
                }
            }));
        }
        long t1 = System.nanoTime();
        go.countDown();
        for (Thread t : senders) t.join(30_000);
        Map<String, List<String>> load = new HashMap<>();
        Map<String, List<String>> side = new HashMap<>();
        for (int i = 0; i < n; i++) {
            Client c = clients.get(i);
            boolean inSide = i % 2 == 1;
            int oks = perClient + (inSide ? sidePer + 2 : 1);       // one per MSG and one per JOIN
            Map<String, List<String>> got = c.collectRooms(Map.of("load", n * perClient, "side", inSide ? (n / 2) * sidePer : 0), oks, 60_000);
            if (got == null) {
                fail(3, "every member gets all 1,000 load messages and all 250 side messages",
                    c.user + " got " + c.lastCollect,
                    "hint:     no lost messages under concurrency: is a shared collection unsynchronized?\n" + main.errTail());
                return;
            }
            load.put(c.user, got.get("load"));
            if (inSide) side.put(c.user, got.get("side"));
        }
        pass(3, "every member got all 1,000 load and 250 side messages (" + (System.nanoTime() - t1) / 1_000_000 + " ms)");
        String o1 = sameOrder(load), o2 = sameOrder(side);
        if (o1 != null || o2 != null) fail(3, "all 50 members see room load in one order, all 25 see side in one order",
            o1 != null ? "room load: " + o1 : "room side: " + o2,
            "hint:     the order is decided once per room (sequence + enqueue under the room's lock),\n"
                + "          and each member's writer sends its queue in order.");
        else pass(3, "all 50 members see room load in one order, all 25 see side in one order");
        List<String> senderNames = clients.stream().map(c -> c.user + "-").toList();
        String f1 = fifo(load.get("u01"), senderNames);
        if (f1 != null) fail(3, "each sender's messages arrive in the order sent", f1, "");
        else pass(3, "each sender's messages arrive in the order sent");
    }

    // ───────────────────────────── stage 4 ─────────────────────────────

    static void stage4() throws Exception {
        int count = 4000;
        String pad = "x".repeat(3880);
        Client slow = Client.authed(main, "slowpoke", 4096);   // tiny receive buffer
        Client fast1 = Client.authed(main, "fast1");
        Client fast2 = Client.authed(main, "fast2");
        Client talker = Client.authed(main, "talker");
        Client watcher = Client.authed(main, "watcher");
        for (Client c : List.of(slow, fast1, fast2, talker)) c.send("JOIN busy");
        if (!waitWho(watcher, "busy", 4, 10_000)) {
            fail(4, "4 members join room busy", "WHO busy: " + watcher.lastCollect, "");
            return;
        }
        Thread.sleep(300);
        for (Client c : List.of(fast1, fast2, talker)) c.drain();
        slow.pause();                                         // slowpoke stops reading from here on
        for (Client c : List.of(fast1, fast2, talker)) c.startCounting("busy");
        long t0 = System.nanoTime();
        Thread sender = Thread.ofPlatform().daemon().start(() -> {
            for (int i = 1; i <= count; i++) talker.send("MSG busy " + i + " " + pad);
        });
        long deadline = System.nanoTime() + 30_000_000_000L;
        while (System.nanoTime() < deadline && (fast1.counted.get() < count || fast2.counted.get() < count)) Thread.sleep(50);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (fast1.counted.get() < count || fast2.counted.get() < count) {
            fail(4, "while slowpoke never reads, the fast members still get all " + count + " messages (~16 MB) within 30 s",
                "got:      fast1 " + fast1.counted.get() + ", fast2 " + fast2.counted.get() + " of " + count + " after 30 s",
                "hint:     something waits on slowpoke's socket while holding a lock everyone needs. A broadcast must\n"
                    + "          only put frames into each member's bounded queue; a per-client writer does the blocking write.");
            return;
        }
        pass(4, "while slowpoke never reads, fast1 and fast2 got all " + count + " messages (~16 MB) in " + ms + " ms");
        if (fast1.countOrderBroken != null || fast2.countOrderBroken != null) {
            fail(4, "the fast members get the messages in order", String.valueOf(fast1.countOrderBroken != null
                ? fast1.countOrderBroken : fast2.countOrderBroken), "");
        } else pass(4, "the fast members get the messages in order");
        sender.join(10_000);
        if (!waitWho(watcher, "busy", 3, 20_000) || watcher.lastWho.contains("slowpoke")) {
            fail(4, "slowpoke is disconnected once its outbound queue is full (no longer in WHO busy)",
                "WHO busy after 20 s: " + watcher.lastWho,
                "hint:     give each client a bounded queue (--max-queue frames; this server runs with 2048).\n"
                    + "          When an offer fails, stop queueing for that client and disconnect it. An unbounded queue just grows forever.");
            return;
        }
        pass(4, "slowpoke is disconnected once its outbound queue is full (no longer in WHO busy)");
        List<String> rest = fast1.counting ? fast1.takeNonMsg(5000) : List.of();
        if (!rest.contains("LEFT busy slowpoke")) {
            fail(4, "the others see LEFT busy slowpoke", "fast1's other frames: " + rest, "");
        } else pass(4, "the others see LEFT busy slowpoke");
        slow.resume();
        List<String> tail = slow.readToEnd(15_000);
        String last = tail.isEmpty() ? "(nothing)" : tail.get(tail.size() - 1);
        int msgs = (int) tail.stream().filter(s -> s.startsWith("MSG busy")).count();
        String lastFrame = tail.size() >= 2 ? tail.get(tail.size() - 2) : "(nothing)";
        if (!(last.equals(EOF) || last.equals(RESET)) || !lastFrame.equals("ERR 503 slow_consumer")) {
            fail(4, "slowpoke, reading again, finds ERR 503 slow_consumer as its last frame, then the end of the stream",
                "expected: … MSG busy …, ERR 503 slow_consumer, " + EOF + "\ngot:      " + msgs + " MSG frames, then "
                    + tail.subList(Math.max(0, tail.size() - 3), tail.size()).stream().map(s -> abbreviate(s, 40)).toList(),
                "hint:     on overflow: clear the queue, queue the final ERR, let the writer send it, then close.");
        } else pass(4, "slowpoke, reading again, finds ERR 503 slow_consumer as its last frame (after " + msgs
            + " of " + count + " messages), then the end of the stream");
    }

    // ───────────────────────────── stage 5 ─────────────────────────────

    static void stage5() throws Exception {
        String token = login(main, "dave");
        Client d = Client.open(main);
        byte[] auth = frame("AUTH " + token);
        d.sendSlices(List.of(slice(auth, 0, 2), slice(auth, 2, 4 + 10), slice(auth, 14, auth.length)), 150);
        expectFrames(5, "a frame split into 3 writes (one cuts the length prefix in half)", d,
            "AUTH <token> in 3 pieces, 150 ms apart", List.of("OK dave"),
            "hint:     one read() is not one frame (L30): readFully until you have 4 length bytes, then the payload.");
        d.sendRaw(concat(frame("JOIN frag"), frame("WHO frag")));
        expectFrames(5, "two frames in one write", d, "JOIN frag + WHO frag in a single write",
            List.of("OK", "JOINED frag dave", "OK dave"), "hint:     don't throw away bytes after the first frame.");
        byte[] split = frame("MSG frag one byte at a time");
        List<byte[]> bytes = new ArrayList<>();
        for (int i = 0; i < split.length; i++) bytes.add(slice(split, i, i + 1));
        d.sendSlices(bytes, 15);
        expectFrames(5, "a frame sent one byte at a time", d, "MSG frag one byte at a time, 1 byte per write",
            List.of("OK", "MSG frag dave one byte at a time"), "");
        expect(5, "an unknown command", d, "FLY away", "ERR 400 unknown_command");
        expect(5, "commands are case-sensitive", d, "join frag", "ERR 400 unknown_command");
        d.sendRaw(frame(""));
        expectFrames(5, "an empty frame", d, "a frame of length 0", List.of("ERR 400 unknown_command"), "");
        expect(5, "a missing argument", d, "JOIN", "ERR 400 bad_args");
        expect(5, "an extra argument", d, "JOIN frag extra", "ERR 400 bad_args");
        expect(5, "QUIT takes no argument", d, "QUIT now", "ERR 400 bad_args");
        expect(5, "a room name with a bad character", d, "JOIN bad/room", "ERR 400 bad_room");
        expect(5, "a room name of 33 characters", d, "JOIN " + "r".repeat(33), "ERR 400 bad_room");
        expect(5, "MSG without text", d, "MSG frag", "ERR 400 bad_args");
        expect(5, "MSG with empty text", d, "MSG frag ", "ERR 400 bad_text");
        expect(5, "MSG text with a control character", d, "MSG frag tab\there", "ERR 400 bad_text");
        expect(5, "MSG text of exactly 4000 bytes (2000 × 'é', 2 bytes each)", d, "MSG frag " + "é".repeat(2000),
            List.of("OK", "MSG frag dave " + "é".repeat(2000)), "hint:     the limit is 4000 UTF-8 bytes, not characters.");
        expect(5, "MSG text of 4002 bytes (2001 × 'é') gets ERR 400 text_too_long", d, "MSG frag " + "é".repeat(2001),
            List.of("ERR 400 text_too_long"), "hint:     count bytes: text.toByteArray().size / getBytes(UTF_8).length.");
        expect(5, "a frame of exactly 4096 bytes is accepted (its text is too long, so text_too_long, not 413)", d,
            "MSG frag " + "y".repeat(4096 - 9), List.of("ERR 400 text_too_long"), "hint:     4096 is allowed: reject length > 4096.");
        d.sendRaw(frame(new byte[] {(byte) 0xC3, 0x28}));
        expectFrames(5, "invalid UTF-8 gets ERR 400 bad_utf8 and the connection stays usable", d,
            "a frame with bytes C3 28 (not UTF-8)", List.of("ERR 400 bad_utf8"),
            "hint:     decode with a CharsetDecoder set to REPORT; new String(bytes) silently inserts U+FFFD.");
        expect(5, "…still usable after bad UTF-8", d, "WHO frag", "OK dave");

        Client big = Client.open(main);
        big.sendRaw(ByteBuffer.allocate(4).putInt(4097).array());
        big.sendRaw(new byte[4097]);
        expectFrames(5, "a length of 4097 gets ERR 413 frame_too_large, then the server closes", big,
            "length prefix 4097 + 4097 bytes", List.of("ERR 413 frame_too_large", EOF),
            "hint:     check the length before allocating; after the error you can't find the next frame, so close.");
        Client neg = Client.open(main);
        neg.sendRaw(new byte[] {(byte) 0x80, 0, 0, 0});
        expectFrames(5, "a length of 2^31 (negative as a signed int) gets ERR 413 frame_too_large, then close", neg,
            "length prefix 80 00 00 00", List.of("ERR 413 frame_too_large", EOF),
            "hint:     the length is unsigned: readInt() gives a negative number here.");

        Client erin = Client.authed(main, "erin");
        expect(5, "erin joins", erin, "JOIN frag", "OK", "JOINED frag erin");
        expectFrames(5, "erin joins", d, "", List.of("JOINED frag erin"), "");
        byte[] half = frame("MSG frag never finished");
        erin.sendRaw(slice(half, 0, 10));
        erin.close();
        expectFrames(5, "a client that dies mid-frame is cleaned up", d, "(erin sent half a frame and closed)",
            List.of("LEFT frag erin"), "hint:     EOF inside a frame is still the end of the client: leave its rooms.");
        expect(5, "…and the server carries on", d, "WHO frag", "OK dave");

        // idle timeout, on the quick server (--idle-timeout 2)
        Server q = quick();
        Client idle = Client.open(q);
        long t0 = System.nanoTime();
        List<String> got = idle.readToEnd(12_000);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (!got.equals(List.of("ERR 408 idle_timeout", EOF)) || ms < 1500) {
            fail(5, "a silent client gets ERR 408 idle_timeout and is closed (server run with --idle-timeout 2)",
                "expected: ERR 408 idle_timeout, " + EOF + " after about 2 s\ngot:      " + got + " after " + ms + " ms",
                "hint:     socket.soTimeout = idle timeout; catch SocketTimeoutException, send the frame, close.");
        } else pass(5, "a silent client gets ERR 408 idle_timeout and is closed after " + ms + " ms (--idle-timeout 2)");
        Client chatty = Client.open(q);
        boolean ok = true;
        String why = "";
        for (int i = 0; i < 8 && ok; i++) {
            chatty.send("WHO quiet");                       // not logged in: any frame counts as activity
            String f = chatty.next(5000);
            if (!"ERR 401 not_authenticated".equals(f)) { ok = false; why = "reply " + (i + 1) + " was " + f; }
            Thread.sleep(500);
        }
        if (!ok) fail(5, "a client that sends a frame every 0.5 s is not timed out (4 s, --idle-timeout 2)", why,
            "hint:     the timeout is for silence: every frame received restarts it.");
        else pass(5, "a client that sends a frame every 0.5 s is not timed out (4 s, --idle-timeout 2)");
    }

    // ───────────────────────────── stage 6 ─────────────────────────────

    static void stage6() throws Exception {
        String token = login(main, "sse1");
        Resp r = get(main, "/rooms/sse/events", null);
        if (r.status != 401 || !r.headers.firstValue("www-authenticate").orElse("").startsWith("Bearer")) {
            fail(6, "no token gets 401 with WWW-Authenticate: Bearer", "expected: 401, WWW-Authenticate: Bearer\ngot:      "
                + r + ", WWW-Authenticate: " + r.headers.firstValue("www-authenticate").orElse("(none)"), "");
        } else pass(6, "no token gets 401 with WWW-Authenticate: Bearer");
        expectHttp(6, "a bad token gets 401 bad_token", get(main, "/rooms/sse/events", "garbage"), 401, "bad_token",
            "GET /rooms/sse/events, Authorization: Bearer garbage", "");
        Server q = quick();
        String old = login(q, "bob");
        Thread.sleep(2500);
        expectHttp(6, "an expired token gets 401 token_expired (--token-ttl 1, waited 2.5 s)",
            get(q, "/rooms/sse/events", old), 401, "token_expired", "GET /rooms/sse/events with an expired token", "");
        expectHttp(6, "a bad room name gets 400 bad_room", get(main, "/rooms/no!pe/events", token), 400, "bad_room",
            "GET /rooms/no!pe/events", "");
        Resp nf = get(main, "/nothing/here", token);
        if (nf.status != 404) fail(6, "an unknown path gets 404", "expected: 404\ngot:      " + nf, "");
        else pass(6, "an unknown path gets 404");
        Resp pm = send(main, HttpRequest.newBuilder(uri(main, "/rooms/sse/events"))
            .header("Authorization", "Bearer " + token).POST(HttpRequest.BodyPublishers.noBody()));
        if (pm.status != 405) fail(6, "POST to the events URL gets 405", "expected: 405\ngot:      " + pm, "");
        else pass(6, "POST to the events URL gets 405");

        Sse sse = Sse.open(main, "/rooms/sse/events", token);
        if (sse.status != 200 || !sse.contentType.startsWith("text/event-stream")) {
            fail(6, "GET /rooms/sse/events with a token streams text/event-stream", "expected: 200, Content-Type: text/event-stream\n"
                + "got:      " + sse.status + ", Content-Type: " + sse.contentType, "");
            return;
        }
        String first = sse.line(5000);
        if (first == null || !first.startsWith(":")) {
            fail(6, "the stream opens with a comment line (': ok')", "expected: ': ok' as the first line, at once\ngot:      " + first,
                "hint:     write it and flush right after sendResponseHeaders, so the client knows it's subscribed.");
            return;
        }
        pass(6, "GET /rooms/sse/events with a token streams text/event-stream, opening with ': ok'");
        Client s1 = Client.authed(main, "sse1");
        Client s2 = Client.authed(main, "sse2");
        expect(6, "sse1 joins", s1, "JOIN sse", "OK", "JOINED sse sse1");
        expect(6, "sse2 joins", s2, "JOIN sse", "OK", "JOINED sse sse2");
        expectFrames(6, "sse2 joins", s1, "", List.of("JOINED sse sse2"), "");
        var go = new CountDownLatch(1);
        Thread a = Thread.ofPlatform().start(() -> { await(go); for (int i = 1; i <= 20; i++) s1.send("MSG sse p" + i); });
        Thread b = Thread.ofPlatform().start(() -> { await(go); for (int i = 1; i <= 20; i++) s2.send("MSG sse q" + i); });
        go.countDown();
        a.join(10_000);
        b.join(10_000);
        List<String> tcp = s1.collectMsgs("sse", 40, 20, 15_000);
        if (tcp == null) { fail(6, "40 messages reach the TCP members", "sse1 got " + s1.lastCollect, ""); return; }
        if (s2.collectMsgs("sse", 40, 20, 15_000) == null) { fail(6, "40 messages reach the TCP members", "sse2 got " + s2.lastCollect, ""); return; }
        expect(6, "sse2 leaves", s2, "LEAVE sse", "OK");
        expectFrames(6, "sse2 leaves", s1, "", List.of("LEFT sse sse2"), "");
        List<String[]> events = new ArrayList<>();
        String err = null;
        long deadline = System.nanoTime() + 15_000_000_000L;
        while (events.size() < 43 && err == null && System.nanoTime() < deadline) {
            String[] ev = sse.event(deadline);
            if (ev == null) break;
            if (ev.length == 1) err = ev[0]; else events.add(ev);
        }
        List<String> data = events.stream().map(e -> e[1]).toList();
        List<String> expected = new ArrayList<>(List.of("JOINED sse sse1", "JOINED sse sse2"));
        tcp.forEach(m -> expected.add(m));
        expected.add("LEFT sse sse2");
        if (err != null || !data.equals(expected)) {
            fail(6, "the SSE stream carries the room's events (JOINED, MSG, LEFT) in the members' order",
                err != null ? err : "expected: " + summarize(expected) + "\ngot:      " + summarize(data),
                "hint:     each event is 'id: <n>', 'data: <the same line TCP members get>', then a blank line.\n"
                    + "          The watcher subscribes to the room like a member, without being one.");
            return;
        }
        pass(6, "the SSE stream carries the room's 43 events (JOINED, MSG, LEFT) in the members' order");
        String ids = null;
        for (int i = 1; i < events.size() && ids == null; i++) {
            long prev = parseLong(events.get(i - 1)[0]), cur = parseLong(events.get(i)[0]);
            if (cur != prev + 1) ids = "event " + (i + 1) + " has id " + events.get(i)[0] + " after id " + events.get(i - 1)[0];
        }
        if (ids != null) fail(6, "SSE ids are the room's sequence numbers: consecutive", ids,
            "hint:     number every room event under the room's lock; use that number as the id.");
        else pass(6, "SSE ids are the room's sequence numbers: consecutive");
        expect(6, "the watcher is not a member", s1, "WHO sse", "OK sse1");
        sse.close();
    }

    // ───────────────────────────── stage 7 ─────────────────────────────

    static void stage7() throws Exception {
        Server s = Server.start(List.of("--tcp-port", "0", "--http-port", "0", "--users", usersFile.toString()));
        if (s.tcpPort < 0) { fail(7, "a fresh server starts", s.describeNoReady(), s.errTail()); return; }
        Client t1 = Client.authed(s, "t1");
        Client t2 = Client.authed(s, "t2");
        Client t3 = Client.authed(s, "t3");
        Client anon = Client.open(s);
        expect(7, "t1 joins", t1, "JOIN end", "OK", "JOINED end t1");
        expect(7, "t2 joins", t2, "JOIN end", "OK", "JOINED end t2");
        expectFrames(7, "t2 joins", t1, "", List.of("JOINED end t2"), "");
        Sse sse = Sse.open(s, "/rooms/end/events", login(s, "t1"));
        String first = sse.line(5000);
        if (sse.status != 200 || first == null) { fail(7, "an SSE watcher connects", "status " + sse.status, ""); return; }
        expect(7, "t3 joins a room of its own", t3, "JOIN flood", "OK", "JOINED flood t3");
        t3.pause();                                       // a client that isn't reading must not hold up shutdown
        String big = "z".repeat(3900);
        for (int i = 0; i < 300; i++) t3.send("MSG flood " + big);   // ~2.4 MB of its own echoes, unread
        expect(7, "a message before shutdown", t1, "MSG end last words", "OK", "MSG end t1 last words");
        long t0 = System.nanoTime();
        s.process.toHandle().destroy();                   // SIGTERM, like kill <pid>
        for (Client c : List.of(t1, t2, anon)) {
            List<String> got = c.readToEnd(10_000);
            List<String> want = c == t2 ? List.of("MSG end t1 last words", "ERR 503 shutting_down", EOF)
                : List.of("ERR 503 shutting_down", EOF);
            if (!got.equals(want)) {
                fail(7, "on SIGTERM every client gets ERR 503 shutting_down as its last frame, then the end of the stream",
                    "client: " + (c.user == null ? "(not authenticated)" : c.user) + "\nexpected: " + want + "\ngot:      " + got,
                    "hint:     a shutdown hook (Runtime.addShutdownHook) closes the listener, queues the final frame for\n"
                        + "          every client, waits briefly for writers to flush, then closes the sockets.\n" + s.errTail());
                return;
            }
        }
        pass(7, "on SIGTERM every client gets ERR 503 shutting_down as its last frame, then the end of the stream");
        String ev = null;
        long dl = System.nanoTime() + 10_000_000_000L;
        while (System.nanoTime() < dl) {
            String l = sse.line(Math.max(1, (dl - System.nanoTime()) / 1_000_000));
            if (l == null || l.equals(EOF)) break;
            if (l.startsWith("event:")) { ev = l; break; }
        }
        if (!"event: shutdown".equals(ev)) fail(7, "the SSE stream gets 'event: shutdown' before it ends",
            "expected: event: shutdown\ngot:      " + ev, "");
        else pass(7, "the SSE stream gets 'event: shutdown' before it ends");
        boolean exited = s.process.waitFor(15, TimeUnit.SECONDS);
        long ms = (System.nanoTime() - t0) / 1_000_000;
        if (!exited) {
            fail(7, "the process exits within 15 s of SIGTERM (a client that never reads included)",
                "still running after 15 s", "hint:     don't wait forever for a writer stuck on a client that isn't reading;\n"
                    + "          give writers a couple of seconds, then close the sockets.\n" + s.errTail());
            return;
        }
        int code = s.process.exitValue();
        if (code != 143 && code != 0) fail(7, "the process exits with 143 (128 + SIGTERM) or 0",
            "got exit code " + code, "hint:     don't call System.exit/exitProcess inside a shutdown hook.\n" + s.errTail());
        else pass(7, "the process exits within 15 s of SIGTERM (took " + ms + " ms, exit code " + code + ")");
        try (Socket probe = new Socket(InetAddress.getLoopbackAddress(), s.tcpPort)) {
            fail(7, "nothing listens on the TCP port afterwards", "a connection to " + s.tcpPort + " still succeeded", "");
        } catch (ConnectException e) {
            pass(7, "nothing listens on the TCP port afterwards");
        }
    }

    // ───────────────────────────── order helpers ─────────────────────────────

    /** null if every list is identical; otherwise where the first two that differ part ways. */
    static String sameOrder(Map<String, List<String>> seen) {
        String refUser = null;
        List<String> ref = null;
        for (var e : new java.util.TreeMap<>(seen).entrySet()) {
            if (ref == null) { refUser = e.getKey(); ref = e.getValue(); continue; }
            List<String> other = e.getValue();
            for (int i = 0; i < Math.min(ref.size(), other.size()); i++) {
                if (!ref.get(i).equals(other.get(i))) {
                    return "message #" + (i + 1) + ": " + refUser + " saw '" + abbreviate(ref.get(i), 40) + "' but "
                        + e.getKey() + " saw '" + abbreviate(other.get(i), 40) + "'";
                }
            }
        }
        return null;
    }

    /** null if, for each sender prefix, the trailing numbers increase. */
    static String fifo(List<String> msgs, List<String> prefixes) {
        Map<String, Integer> last = new HashMap<>();
        for (String m : msgs) {
            String text = m.substring(m.indexOf(' ', m.indexOf(' ', 4) + 1) + 1);   // MSG room user TEXT
            for (String p : prefixes) {
                if (text.startsWith(p)) {
                    int k = Integer.parseInt(text.substring(p.length()));
                    int prev = last.getOrDefault(p, 0);
                    if (k <= prev) return "'" + p + k + "' arrived after '" + p + prev + "'";
                    last.put(p, k);
                }
            }
        }
        return null;
    }

    static boolean waitWho(Client c, String room, int want, long ms) throws Exception {
        long deadline = System.nanoTime() + ms * 1_000_000;
        while (System.nanoTime() < deadline) {
            c.send("WHO " + room);
            String r = c.next(5000);
            c.lastWho = String.valueOf(r);
            c.lastCollect = c.lastWho;
            if (r == null || !r.startsWith("OK")) return false;
            int n = r.equals("OK") ? 0 : r.split(" ").length - 1;
            if (n == want) return true;
            Thread.sleep(100);
        }
        return false;
    }

    // ───────────────────────────── expectations ─────────────────────────────

    static void expect(int stage, String name, Client c, String send, String... want) throws Exception {
        expect(stage, name, c, send, List.of(want), "");
    }

    static void expect(int stage, String name, Client c, String send, List<String> want, String hint) throws Exception {
        c.send(send);
        expectFrames(stage, name, c, "sent:     " + abbreviate(send, 70), want, hint);
    }

    static void expectFrames(int stage, String name, Client c, String sent, List<String> want, String hint) throws Exception {
        List<String> got = new ArrayList<>();
        for (String w : want) {
            String f = c.next(w.equals(EOF) ? 8000 : 5000);
            got.add(f == null ? "(nothing within 5 s)" : f);
            if (f == null || !f.equals(w) && !(w.equals(EOF) && f.equals(RESET))) {
                String sentLine = sent.isEmpty() ? "" : (sent.startsWith("sent:") ? sent : "sent:     " + sent) + "\n";
                fail(stage, name + (c.user != null ? " [" + c.user + "]" : ""),
                    sentLine + "expected: " + summarize(want) + "\ngot:      " + summarize(got),
                    (hint.isEmpty() ? "" : hint + "\n") + (f == null ? main == null ? "" : serverErr() : ""));
                throw new Abort();
            }
        }
        pass(stage, name + (c.user != null ? " [" + c.user + "]" : ""));
    }

    static void expectHttp(int stage, String name, Resp r, int status, String bodyHas, String sent, String hint) {
        if (r.status != status || !r.body.contains(bodyHas)) {
            fail(stage, name, "sent:     " + sent + "\nexpected: " + status + " with a body containing " + bodyHas
                + "\ngot:      " + r, hint);
        } else pass(stage, name);
    }

    static String summarize(List<String> frames) {
        List<String> shown = frames.stream().map(s -> abbreviate(s, 60)).toList();
        if (shown.size() > 8) {
            return shown.subList(0, 4) + " … (" + shown.size() + " in all) … " + shown.subList(shown.size() - 3, shown.size());
        }
        return shown.toString();
    }

    static String abbreviate(String s, int max) {
        if (s == null) return "null";
        return s.length() <= max ? s : s.substring(0, max - 15) + "…(" + s.length() + " chars)";
    }

    // ───────────────────────────── servers ─────────────────────────────

    static List<String> cmdline(List<String> args) {
        List<String> cmd = new ArrayList<>(List.of(launcher.toString()));
        cmd.addAll(args);
        return cmd;
    }

    static Server quick() throws Exception {
        if (quick == null) {
            quick = Server.start(List.of("--tcp-port", "0", "--http-port", "0", "--users", usersFile.toString(),
                "--token-ttl", "1", "--idle-timeout", "2"));
            if (quick.tcpPort < 0) {
                fail(1, "starts with --token-ttl 1 --idle-timeout 2", quick.describeNoReady(),
                    "hint:     both options take a number of seconds.\n" + quick.errTail());
                throw new Abort();
            }
        }
        return quick;
    }

    static String serverErr() {
        return main == null ? "" : main.errTail();
    }

    static final class Server {
        final Process process;
        final List<String> out = new CopyOnWriteArrayList<>();
        final List<String> err = new CopyOnWriteArrayList<>();
        int tcpPort = -1, httpPort = -1;

        Server(Process p) { process = p; }

        static Server start(List<String> args) throws Exception {
            var pb = new ProcessBuilder(cmdline(args));
            pb.environment().put("JAVA_OPTS", "-Xmx512m");
            Server s = new Server(pb.start());
            servers.add(s);
            s.process.getOutputStream().close();
            var ready = new CountDownLatch(1);
            Pattern p = Pattern.compile("ready tcp=(\\d+) http=(\\d+)");
            Thread.ofPlatform().daemon().start(() -> pump(s.process.getInputStream(), s.out, line -> {
                Matcher m = p.matcher(line);
                if (m.matches() && s.tcpPort < 0) {
                    s.httpPort = Integer.parseInt(m.group(2));
                    s.tcpPort = Integer.parseInt(m.group(1));
                    ready.countDown();
                }
            }));
            Thread.ofPlatform().daemon().start(() -> pump(s.process.getErrorStream(), s.err, line -> { }));
            long deadline = System.nanoTime() + 30_000_000_000L;
            while (System.nanoTime() < deadline && !ready.await(100, TimeUnit.MILLISECONDS)) {
                if (!s.process.isAlive()) { ready.await(300, TimeUnit.MILLISECONDS); break; }
            }
            return s;
        }

        static void pump(InputStream in, List<String> sink, java.util.function.Consumer<String> onLine) {
            try (var r = new java.io.BufferedReader(new java.io.InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    if (sink.size() < 200) sink.add(line);
                    onLine.accept(line.trim());
                }
            } catch (IOException ignored) {
            }
        }

        String describeNoReady() {
            String exit = process.isAlive() ? "still running, no ready line" : "exited with code " + process.exitValue();
            return exit + (out.isEmpty() ? "; stdout empty" : "; stdout: " + abbreviate(String.join(" | ", out), 200));
        }

        String errTail() {
            if (err.isEmpty()) return "";
            List<String> tail = err.subList(Math.max(0, err.size() - 6), err.size());
            List<String> shown = new ArrayList<>();
            for (String l : tail) {
                String rest = abbreviate(l, 600);
                while (rest.length() > 110) { shown.add("  | " + rest.substring(0, 110)); rest = "  " + rest.substring(110); }
                shown.add("  | " + rest);
            }
            return "server stderr (last lines):\n" + String.join("\n", shown);
        }

        void stop() {
            if (!process.isAlive()) return;
            process.toHandle().destroy();
            try {
                if (!process.waitFor(10, TimeUnit.SECONDS)) process.destroyForcibly().waitFor(5, TimeUnit.SECONDS);
            } catch (InterruptedException ignored) {
            }
        }
    }

    static void stopEverything() {
        closeClients();
        for (Server s : servers) s.stop();
        for (Server s : servers) if (s.process.isAlive()) s.process.destroyForcibly();
    }

    static void closeClients() {
        for (Socket s : sockets) try { s.close(); } catch (IOException ignored) { }
        sockets.clear();
    }

    // ───────────────────────────── HTTP ─────────────────────────────

    record Resp(int status, String body, java.net.http.HttpHeaders headers) {
        String contentType() { return headers.firstValue("content-type").orElse(""); }

        @Override public String toString() { return status + " " + abbreviate(body.isEmpty() ? "(empty body)" : body, 120); }
    }

    static URI uri(Server s, String path) { return URI.create("http://127.0.0.1:" + s.httpPort + path); }

    static Resp post(Server s, String path, String body) throws Exception {
        return send(s, HttpRequest.newBuilder(uri(s, path)).header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body)));
    }

    static Resp get(Server s, String path, String bearer) throws Exception {
        var b = HttpRequest.newBuilder(uri(s, path)).GET();
        if (bearer != null) b.header("Authorization", "Bearer " + bearer);
        return send(s, b);
    }

    static Resp send(Server s, HttpRequest.Builder b) throws Exception {
        try {
            var r = http.send(b.timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
            return new Resp(r.statusCode(), r.body(), r.headers());
        } catch (IOException e) {
            return new Resp(-1, "(no HTTP response: " + e + ")", java.net.http.HttpHeaders.of(Map.of(), (x, y) -> true));
        }
    }

    static String login(Server s, String user) throws Exception {
        Resp r = post(s, "/login", "{\"user\":\"" + user + "\",\"password\":\"" + password(user) + "\"}");
        String t = jsonString(r.body, "token");
        if (r.status != 200 || t == null) {
            fail(1, "POST /login for " + user, "expected: 200 with a token\ngot:      " + r, s.errTail());
            throw new Abort();
        }
        return t;
    }

    static String jsonString(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : null;
    }

    static String b64d(String s) {
        try { return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8); } catch (Exception e) { return "(not base64url)"; }
    }

    static String b64e(String s) { return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }

    static long parseLong(String s) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return Long.MIN_VALUE; }
    }

    /** One SSE stream, read line by line on its own thread. */
    static final class Sse {
        int status;
        String contentType = "";
        final LinkedBlockingQueue<String> lines = new LinkedBlockingQueue<>();
        InputStream body;

        static Sse open(Server s, String path, String token) throws Exception {
            Sse sse = new Sse();
            var req = HttpRequest.newBuilder(uri(s, path)).header("Authorization", "Bearer " + token)
                .header("Accept", "text/event-stream").GET().build();
            var future = http.sendAsync(req, HttpResponse.BodyHandlers.ofInputStream());
            HttpResponse<InputStream> r;
            try {
                r = future.get(10, TimeUnit.SECONDS);
            } catch (Exception e) {
                sse.status = -1;
                return sse;
            }
            sse.status = r.statusCode();
            sse.contentType = r.headers().firstValue("content-type").orElse("");
            sse.body = r.body();
            Thread.ofPlatform().daemon().start(() -> {
                try (var rd = new java.io.BufferedReader(new java.io.InputStreamReader(sse.body, StandardCharsets.UTF_8))) {
                    String l;
                    while ((l = rd.readLine()) != null) sse.lines.add(l);
                } catch (IOException ignored) {
                }
                sse.lines.add(EOF);
            });
            return sse;
        }

        String line(long ms) throws InterruptedException { return lines.poll(ms, TimeUnit.MILLISECONDS); }

        /** {id, data} for the next event, {problem} for a malformed one, null on timeout or end. Skips comments. */
        String[] event(long deadline) throws InterruptedException {
            String id = null, data = null;
            while (true) {
                String l = line(Math.max(1, (deadline - System.nanoTime()) / 1_000_000));
                if (l == null || l.equals(EOF)) return null;
                if (l.startsWith(":")) continue;
                if (l.isEmpty()) {
                    if (id == null && data == null) continue;
                    if (id == null || data == null) return new String[] {"an event without both an id: and a data: line (id="
                        + id + ", data=" + data + ")"};
                    return new String[] {id, data};
                }
                if (l.startsWith("id: ")) id = l.substring(4);
                else if (l.startsWith("data: ")) data = data == null ? l.substring(6) : data + "\n" + l.substring(6);
                else if (!l.startsWith("event:") && !l.startsWith("retry:")) return new String[] {"unexpected line '" + l + "'"};
            }
        }

        void close() { try { body.close(); } catch (Exception ignored) { } }
    }

    // ───────────────────────────── TCP clients ─────────────────────────────

    static byte[] frame(String text) { return frame(text.getBytes(StandardCharsets.UTF_8)); }

    static byte[] frame(byte[] payload) { return ByteBuffer.allocate(4 + payload.length).putInt(payload.length).put(payload).array(); }

    static byte[] slice(byte[] b, int from, int to) { return java.util.Arrays.copyOfRange(b, from, to); }

    static byte[] concat(byte[] a, byte[] b) { return ByteBuffer.allocate(a.length + b.length).put(a).put(b).array(); }

    static void await(CountDownLatch l) {
        try { l.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static final class Client {
        final Socket socket;
        final OutputStream out;
        final LinkedBlockingQueue<String> frames = new LinkedBlockingQueue<>();
        String user;
        String lastCollect = "", lastWho = "";
        volatile boolean paused = false;
        final Object pauseLock = new Object();
        // counting mode (stage 4): MSG frames for one room are counted, not stored
        volatile boolean counting = false;
        volatile String countRoom;
        final AtomicInteger counted = new AtomicInteger();
        final AtomicLong lastIndex = new AtomicLong();
        volatile String countOrderBroken;

        Client(Socket s) throws IOException {
            socket = s;
            out = s.getOutputStream();
            sockets.add(s);
            Thread.ofPlatform().daemon().start(this::readLoop);
        }

        static Client open(Server s) throws IOException { return open(s, -1); }

        static Client open(Server s, int receiveBuffer) throws IOException {
            Socket sock = new Socket();
            if (receiveBuffer > 0) sock.setReceiveBufferSize(receiveBuffer);
            sock.setTcpNoDelay(true);
            sock.connect(new java.net.InetSocketAddress(InetAddress.getLoopbackAddress(), s.tcpPort), 5000);
            return new Client(sock);
        }

        static Client authed(Server s, String user) throws Exception { return authed(s, user, -1); }

        static Client authed(Server s, String user, int receiveBuffer) throws Exception {
            String token = login(s, user);
            Client c = open(s, receiveBuffer);
            String r = null;
            for (int attempt = 0; attempt < 50; attempt++) {     // the previous stage's connection may still be closing
                c.send("AUTH " + token);
                r = c.next(5000);
                if (!"ERR 409 already_connected".equals(r)) break;
                Thread.sleep(100);
            }
            if (!("OK " + user).equals(r)) {
                fail(2, "AUTH as " + user, "expected: OK " + user + "\ngot:      " + r, s.errTail());
                throw new Abort();
            }
            c.user = user;
            return c;
        }

        void readLoop() {
            try {
                var in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), 1 << 16));
                while (true) {
                    synchronized (pauseLock) { while (paused) pauseLock.wait(); }
                    int len = in.readInt();
                    if (len < 0 || len > (1 << 20)) { frames.add("<bad frame length " + Integer.toUnsignedString(len) + ">"); return; }
                    byte[] p = new byte[len];
                    in.readFully(p);
                    String f = new String(p, StandardCharsets.UTF_8);
                    if (counting && f.startsWith("MSG " + countRoom + " ")) {
                        int sp = f.indexOf(' ', f.indexOf(' ', 4) + 1);    // MSG room user N text
                        int sp2 = f.indexOf(' ', sp + 1);
                        long idx = parseLong(f.substring(sp + 1, sp2 < 0 ? f.length() : sp2));
                        if (idx != lastIndex.get() + 1 && countOrderBroken == null)
                            countOrderBroken = "message " + idx + " arrived after message " + lastIndex.get();
                        lastIndex.set(idx);
                        counted.incrementAndGet();
                    } else if (!(counting && f.equals("OK"))) {
                        frames.add(f);
                    }
                }
            } catch (EOFException e) {
                frames.add(EOF);
            } catch (IOException e) {
                frames.add(socket.isClosed() ? EOF : RESET);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        void send(String text) { sendRaw(frame(text)); }

        void sendRaw(byte[] bytes) {
            try {
                out.write(bytes);
                out.flush();
            } catch (IOException ignored) {
                // the server closed on us; the reader reports it
            }
        }

        void sendSlices(List<byte[]> slices, long gapMs) throws InterruptedException {
            for (byte[] s : slices) {
                sendRaw(s);
                Thread.sleep(gapMs);
            }
        }

        String next(long ms) throws InterruptedException { return frames.poll(ms, TimeUnit.MILLISECONDS); }

        void drain() { frames.clear(); }

        void pause() { paused = true; }

        void resume() { synchronized (pauseLock) { paused = false; pauseLock.notifyAll(); } }

        void startCounting(String room) { countRoom = room; counting = true; }

        List<String> takeNonMsg(long ms) throws InterruptedException {
            List<String> got = new ArrayList<>();
            long deadline = System.nanoTime() + ms * 1_000_000;
            while (System.nanoTime() < deadline) {
                String f = frames.poll(50, TimeUnit.MILLISECONDS);
                if (f != null) got.add(f);
                if (got.contains("LEFT busy slowpoke")) break;
            }
            return got;
        }

        /** Frames until the connection ends (EOF/reset included as the last item), or the time runs out. */
        List<String> readToEnd(long ms) throws InterruptedException {
            List<String> got = new ArrayList<>();
            long deadline = System.nanoTime() + ms * 1_000_000;
            while (System.nanoTime() < deadline) {
                String f = frames.poll(Math.max(1, (deadline - System.nanoTime()) / 1_000_000), TimeUnit.MILLISECONDS);
                if (f == null) break;
                got.add(f);
                if (f.equals(EOF) || f.equals(RESET)) break;
            }
            return got;
        }

        List<String> collectMsgs(String room, int msgs, int oks, long ms) throws InterruptedException {
            Map<String, List<String>> got = collectRooms(Map.of(room, msgs), oks, ms);
            return got == null ? null : got.get(room);
        }

        /** Collects MSG frames per room until each count is reached and `oks` OK replies arrived. null = timed out. */
        Map<String, List<String>> collectRooms(Map<String, Integer> want, int oks, long ms) throws InterruptedException {
            Map<String, List<String>> got = new HashMap<>();
            want.keySet().forEach(r -> got.put(r, new ArrayList<>()));
            int okCount = 0;
            List<String> other = new ArrayList<>();
            long deadline = System.nanoTime() + ms * 1_000_000;
            while (true) {
                boolean done = okCount == oks;
                for (var e : want.entrySet()) done &= got.get(e.getKey()).size() == e.getValue();
                if (done) return got;
                String f = frames.poll(Math.max(1, (deadline - System.nanoTime()) / 1_000_000), TimeUnit.MILLISECONDS);
                if (f == null || f.equals(EOF) || f.equals(RESET)) {
                    StringBuilder sb = new StringBuilder();
                    want.forEach((r, n) -> sb.append(got.get(r).size()).append(" of ").append(n).append(" MSG ").append(r).append(", "));
                    sb.append(okCount).append(" of ").append(oks).append(" OK replies");
                    if (f != null) sb.append(", then ").append(f);
                    else sb.append(" before the time ran out");
                    if (!other.isEmpty()) sb.append("; other frames: ").append(summarize(other));
                    lastCollect = sb.toString();
                    return null;
                }
                if (f.equals("OK")) { okCount++; continue; }
                boolean matched = false;
                for (String r : want.keySet()) {
                    if (f.startsWith("MSG " + r + " ")) { got.get(r).add(f); matched = true; break; }
                }
                if (!matched && !f.startsWith("JOINED ") && !f.startsWith("LEFT ")) other.add(f);
            }
        }

        void close() { try { socket.close(); } catch (IOException ignored) { } }
    }

    // ───────────────────────────── reporting ─────────────────────────────

    static final class Abort extends RuntimeException {
        Abort() { super(null, null, false, false); }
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
        if (context != null && !context.isEmpty()) for (String l : context.split("\n")) System.out.println("    " + l);
    }
}
