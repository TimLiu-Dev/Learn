package chat;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * One TCP client: a reader thread that parses and handles commands, and a writer thread that
 * drains the outbox onto the socket. Two virtual threads per client (L28).
 */
public final class Connection implements Member {
    /** After its final frame, a connection gets this long to drain before its socket is closed regardless. */
    static final Duration CLOSE_GRACE = Duration.ofSeconds(10);

    private final Socket socket;
    private final Hub hub;
    private final Tokens tokens;
    private final Duration idleTimeout;
    private final Consumer<Connection> onClosed;
    private final Outbox outbox;
    private final Set<Room> joined = ConcurrentHashMap.newKeySet();
    private final CountDownLatch writerDone = new CountDownLatch(1);
    private volatile String user;

    public Connection(Socket socket, Hub hub, Tokens tokens, Duration idleTimeout, int maxQueue,
                      Consumer<Connection> onClosed) {
        this.socket = socket;
        this.hub = hub;
        this.tokens = tokens;
        this.idleTimeout = idleTimeout;
        this.onClosed = onClosed;
        this.outbox = new Outbox(maxQueue);
    }

    @Override
    public String name() {
        String u = user;
        return u == null ? "-" : u;
    }

    @Override
    public boolean isOpen() {
        return !outbox.isClosed();
    }

    public void start() {
        Thread.ofVirtual().name("writer").start(this::writeLoop);
        Thread.ofVirtual().name("reader").start(this::readLoop);
    }

    @Override
    public void reply(String line) {
        if (!outbox.offer(line)) terminate("ERR 503 slow_consumer", true);
    }

    @Override
    public void deliver(long seq, String line) {
        reply(line);
    }

    /**
     * Ends the conversation: {@code last} is the final frame, then the socket closes. Safe to call from any
     * thread, many times; only the first call counts. Leaving rooms happens on a fresh thread, because
     * this may run inside a room's lock and must not take another room's lock (L27: lock ordering).
     */
    public void terminate(String last, boolean dropQueued) {
        if (!outbox.close(last, dropQueued)) return;
        Thread.ofVirtual().name("cleanup").start(() -> {
            for (Room room : joined) room.leave(this, false);
            String u = user;
            if (u != null) hub.logout(u, this);
            if (!awaitFlushed(CLOSE_GRACE.toMillis())) closeSocket();
        });
    }

    /** For shutdown: waits for the final frame to be written. */
    public boolean awaitFlushed(long timeoutMs) {
        try {
            return writerDone.await(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    public void closeSocket() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // already closed
        }
    }

    private void readLoop() {
        try {
            socket.setSoTimeout((int) idleTimeout.toMillis());       // read() gives up after this much silence
            var input = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            try {
                while (true) {
                    byte[] payload = Frames.read(input);
                    if (payload == null) break;
                    if (!isOpen()) continue;                            // after our final frame we only drain
                    String line = Frames.decodeUtf8(payload);
                    if (line == null) reply("ERR 400 bad_utf8");
                    else handle(line);
                }
            } catch (Frames.FrameTooLarge e) {
                terminate("ERR 413 frame_too_large", false);           // we can't find the next frame boundary
                drain(input);
            } catch (SocketTimeoutException e) {
                terminate("ERR 408 idle_timeout", false);
                drain(input);
            }
        } catch (IOException e) {
            // the client vanished mid-frame, or the socket was closed under us
        } finally {
            terminate(null, false);
            awaitFlushed(CLOSE_GRACE.toMillis());
            closeSocket();
            onClosed.accept(this);
        }
    }

    /**
     * Reads and discards until the client closes (or 2 s of silence). Closing a socket that still has
     * unread input sends a TCP reset, which can destroy our final frame before the client reads it.
     */
    private void drain(DataInputStream input) {
        try {
            socket.setSoTimeout(2000);
            byte[] scrap = new byte[8192];
            while (input.read(scrap) != -1) {
                // discard
            }
        } catch (IOException ignored) {
            // timed out or closed: either way we're done
        }
    }

    private void writeLoop() {
        try {
            var out = new BufferedOutputStream(socket.getOutputStream());
            while (true) {
                String line = outbox.take();
                if (line == null) break;
                out.write(Frames.encode(line));
                if (outbox.isEmpty()) out.flush();                     // batch whatever is already waiting
            }
            out.flush();
            socket.shutdownOutput();                                   // FIN: the client reads to the end, then sees EOF
        } catch (IOException | InterruptedException e) {
            // the client is gone; the reader notices too
        } finally {
            writerDone.countDown();
        }
    }

    private void handle(String line) {
        Protocol.Command command;
        switch (Protocol.parse(line)) {
            case Protocol.Err err -> {
                reply(err.toString());
                return;
            }
            case Protocol.Command c -> command = c;
        }
        if (user == null) {
            switch (command) {
                case Protocol.Auth auth -> auth(auth.token());
                case Protocol.Quit q -> terminate("OK", false);
                default -> reply("ERR 401 not_authenticated");
            }
            return;
        }
        switch (command) {
            case Protocol.Auth a -> reply("ERR 409 already_authenticated");
            case Protocol.Join join -> {
                Room room = hub.room(join.room());
                joined.add(room);                                      // before join(), so cleanup can't miss it
                if (!room.join(this)) reply("ERR 409 already_member");
            }
            case Protocol.Leave leave -> {
                Room room = hub.existing(leave.room());
                if (room != null && room.leave(this, true)) joined.remove(room);
                else reply("ERR 403 not_member");
            }
            case Protocol.Msg msg -> {
                Room room = hub.existing(msg.room());
                if (room == null || !room.say(this, msg.text())) reply("ERR 403 not_member");
            }
            case Protocol.Who who -> {
                Room room = hub.existing(who.room());
                var names = room == null ? java.util.List.<String>of() : room.who();
                reply(names.isEmpty() ? "OK" : "OK " + String.join(" ", names));
            }
            case Protocol.Quit q -> terminate("OK", false);
        }
    }

    private void auth(String token) {
        switch (tokens.verify(token)) {
            case TokenCheck.Bad b -> reply("ERR 401 bad_token");
            case TokenCheck.Expired e -> reply("ERR 401 token_expired");
            case TokenCheck.Valid v -> {
                if (hub.login(v.user(), this)) {
                    user = v.user();
                    reply("OK " + v.user());
                } else {
                    reply("ERR 409 already_connected");
                }
            }
        }
    }
}
