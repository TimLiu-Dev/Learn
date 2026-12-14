import com.sun.net.httpserver.*;
import javax.net.ssl.*;
import java.io.InputStream;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.security.KeyStore;
import java.security.cert.*;

// Six HTTPS requests to local servers; four of them should fail.
public class Validate {
    static final char[] PASS = "e15-test-only".toCharArray(); // throwaway test keystores

    static KeyStore load(String file) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(file))) { ks.load(in, PASS); }
        return ks;
    }

    // A server whose certificate chain is the first `certs` entries of the keystore's chain
    static HttpsServer serve(String keystore, int certs) throws Exception {
        KeyStore src = load(keystore);
        Certificate[] chain = src.getCertificateChain("server");
        KeyStore ks = KeyStore.getInstance("PKCS12");
        ks.load(null, null);
        ks.setKeyEntry("server", src.getKey("server", PASS), PASS, java.util.Arrays.copyOf(chain, certs));
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("PKIX");
        kmf.init(ks, PASS);
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(kmf.getKeyManagers(), null, null);
        HttpsServer server = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setHttpsConfigurator(new HttpsConfigurator(ctx));
        server.createContext("/", ex -> { ex.sendResponseHeaders(200, 2); ex.getResponseBody().write("hi".getBytes()); ex.close(); });
        server.start();
        return server;
    }

    static SSLContext trusting(String truststore) throws Exception {
        TrustManagerFactory tmf = TrustManagerFactory.getInstance("PKIX");
        tmf.init(load(truststore));
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, tmf.getTrustManagers(), null);
        return ctx;
    }

    // NEVER DO THIS: a trust manager that accepts any certificate at all
    static SSLContext trustingEverything() throws Exception {
        TrustManager trustAll = new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] c, String a) { }
            public void checkServerTrusted(X509Certificate[] c, String a) { }
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        };
        SSLContext ctx = SSLContext.getInstance("TLS");
        ctx.init(null, new TrustManager[] { trustAll }, null);
        return ctx;
    }

    static void get(String label, SSLContext ctx, String host, HttpsServer server) {
        URI uri = URI.create("https://" + host + ":" + server.getAddress().getPort() + "/");
        try (HttpClient client = HttpClient.newBuilder().sslContext(ctx).build()) {
            HttpResponse<String> r = client.send(HttpRequest.newBuilder(uri).build(), HttpResponse.BodyHandlers.ofString());
            System.out.printf("%-34s %d %s%n", label, r.statusCode(), r.body());
        } catch (Exception e) {
            Throwable root = e;
            while (root.getCause() != null) root = root.getCause();
            System.out.printf("%-34s FAILED %s%n%34s   root cause: %s%n", label,
                    e.getClass().getSimpleName(), "", root.getMessage());
        }
    }

    public static void main(String[] args) throws Exception {
        HttpsServer good = serve("server.p12", 3);      // leaf + intermediate + root
        HttpsServer leafOnly = serve("server.p12", 1);  // forgot the intermediate
        HttpsServer impostor = serve("impostor.p12", 1); // self-signed "CN=localhost"
        try {
            get("1 JDK cacerts, good server", SSLContext.getDefault(), "localhost", good);
            get("2 trust our root, good server", trusting("trust.p12"), "localhost", good);
            get("3 trust our root, leaf only", trusting("trust.p12"), "localhost", leafOnly);
            get("4 trust our root, wrong name", trusting("trust.p12"), "127.0.0.1", good);
            get("5 trust our root, impostor", trusting("trust.p12"), "localhost", impostor);
            get("6 trust everything, impostor", trustingEverything(), "localhost", impostor);
        } finally {
            good.stop(0); leafOnly.stop(0); impostor.stop(0);
        }
    }
}
