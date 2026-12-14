import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

// The members service. One build, three releases: the argument picks which SQL it speaks,
// standing in for three builds you would really deploy one after another.
//   v1: name only    v2: writes both, reads full_name with a fallback    v3: full_name only
public class Members {
    public static void main(String[] args) throws IOException {
        String url = "jdbc:sqlite:" + args[0] + "?busy_timeout=5000";
        String release = args[1];
        AtomicBoolean draining = new AtomicBoolean(false);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 100);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());

        server.createContext("/live", ex -> send(ex, 200, "alive"));
        server.createContext("/ready", ex -> send(ex, draining.get() ? 503 : 200, draining.get() ? "draining" : release));
        server.createContext("/members", ex -> {
            try (Connection c = DriverManager.getConnection(url)) {
                if (ex.getRequestMethod().equals("POST")) {
                    Map<String, String> q = query(ex);
                    String sql = switch (release) {
                        case "v1" -> "INSERT INTO members (name, email) VALUES (?, ?)";
                        case "v2" -> "INSERT INTO members (name, full_name, email) VALUES (?1, ?1, ?2)";
                        default -> "INSERT INTO members (full_name, email) VALUES (?, ?)";
                    };
                    try (PreparedStatement ps = c.prepareStatement(sql)) {
                        ps.setString(1, q.get("name")); ps.setString(2, q.get("email")); ps.executeUpdate();
                    }
                    send(ex, 201, String.valueOf(lastId(c)));
                } else {
                    String path = ex.getRequestURI().getPath();
                    long id = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
                    String column = switch (release) { case "v1" -> "name"; case "v2" -> "COALESCE(full_name, name)"; default -> "full_name"; };
                    try (PreparedStatement ps = c.prepareStatement("SELECT " + column + " FROM members WHERE id = ?")) {
                        ps.setLong(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) send(ex, 200, rs.getString(1) == null ? "" : rs.getString(1)); else send(ex, 404, "");
                        }
                    }
                }
            } catch (Exception e) {
                send(ex, 500, String.valueOf(e.getMessage()));
            }
        });
        server.start();
        System.out.println("PORT " + server.getAddress().getPort());

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            draining.set(true);             // 1. readiness off: the balancer stops sending new requests
            try { Thread.sleep(600); } catch (InterruptedException e) { }   // 2. wait longer than its 200 ms check
            server.stop(5);                 // 3. drain what's in flight, then stop
        }));
    }

    static void send(HttpExchange ex, int status, String body) throws IOException {
        try (ex) {
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(status, bytes.length);
            try (OutputStream out = ex.getResponseBody()) { out.write(bytes); }
        }
    }

    static Map<String, String> query(HttpExchange ex) {
        Map<String, String> q = new HashMap<>();
        for (String kv : ex.getRequestURI().getRawQuery().split("&")) {
            String[] p = kv.split("=", 2);
            q.put(p[0], URLDecoder.decode(p[1], StandardCharsets.UTF_8));
        }
        return q;
    }

    static long lastId(Connection c) throws Exception {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getLong(1);
        }
    }
}
