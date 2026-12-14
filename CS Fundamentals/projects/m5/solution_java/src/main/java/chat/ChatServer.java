package chat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/** Both faces of the chat: the TCP protocol and the HTTP API, sharing one Hub. */
public final class ChatServer {
    private final Options options;
    private final Hub hub = new Hub();
    private final Tokens tokens;
    private final ServerSocket listener;
    private final HttpServer http;
    private final HttpApi api;
    private final Set<Connection> connections = ConcurrentHashMap.newKeySet();
    private volatile boolean stopping = false;

    public ChatServer(Options options, UserStore users) throws IOException {
        this.options = options;
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        this.tokens = new Tokens(secret, options.tokenTtl(), Clock.systemUTC());
        InetAddress loopback = InetAddress.getLoopbackAddress();
        this.listener = new ServerSocket(options.tcpPort(), 1024, loopback);
        this.http = HttpServer.create(new InetSocketAddress(loopback, options.httpPort()), 0);
        this.api = new HttpApi(http, users, tokens, hub, options.maxQueue());
    }

    public int tcpPort() {
        return listener.getLocalPort();
    }

    public int httpPort() {
        return http.getAddress().getPort();
    }

    public void start() {
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.start();
        Thread.ofPlatform().name("accept").start(this::acceptLoop);   // not a daemon: keeps the JVM alive
    }

    private void acceptLoop() {
        while (true) {
            Socket socket;
            try {
                socket = listener.accept();
            } catch (IOException e) {
                return;                                                 // listener closed: shutting down
            }
            var connection = new Connection(socket, hub, tokens, options.idleTimeout(), options.maxQueue(),
                connections::remove);
            connections.add(connection);
            if (stopping) connection.terminate("ERR 503 shutting_down", false);
            connection.start();
        }
    }

    /** Graceful stop: no new clients, every client gets a final frame, then everything closes. */
    public void shutdown() {
        stopping = true;
        try {
            listener.close();
        } catch (IOException ignored) {
            // closing anyway
        }
        for (Connection c : connections) c.terminate("ERR 503 shutting_down", false);
        api.shutdown();
        long deadline = System.nanoTime() + 3_000_000_000L;            // a client that never reads can't hold us up
        for (Connection c : connections) c.awaitFlushed(Math.max(0, (deadline - System.nanoTime()) / 1_000_000));
        for (Connection c : connections) c.closeSocket();
        http.stop(1);
    }
}
