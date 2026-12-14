import javax.net.ssl.*;
import java.io.*;
import java.nio.file.*;
import java.security.KeyStore;

// One TLS 1.3 handshake on 127.0.0.1: server and client in the same JVM.
// Run with -Djavax.net.debug=ssl:handshake to watch every message.
public class Handshake {
    static final char[] PASS = "e15-test-only".toCharArray(); // a throwaway test keystore

    static KeyStore load(String file) throws Exception {
        KeyStore ks = KeyStore.getInstance("PKCS12");
        try (InputStream in = Files.newInputStream(Path.of(file))) { ks.load(in, PASS); }
        return ks;
    }

    public static void main(String[] args) throws Exception {
        // Server: its private key and certificate, from server.p12
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("PKIX");
        kmf.init(load("server.p12"), PASS);
        SSLContext serverCtx = SSLContext.getInstance("TLSv1.3");
        serverCtx.init(kmf.getKeyManagers(), null, null);

        // Client: trusts exactly one certificate, from trust.p12
        TrustManagerFactory tmf = TrustManagerFactory.getInstance("PKIX");
        tmf.init(load("trust.p12"));
        SSLContext clientCtx = SSLContext.getInstance("TLSv1.3");
        clientCtx.init(null, tmf.getTrustManagers(), null);

        try (SSLServerSocket server = (SSLServerSocket) serverCtx.getServerSocketFactory()
                .createServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            Thread t = Thread.ofPlatform().start(() -> {
                try (SSLSocket s = (SSLSocket) server.accept()) {
                    String line = new BufferedReader(new InputStreamReader(s.getInputStream())).readLine();
                    s.getOutputStream().write(("pong to " + line + "\n").getBytes());
                } catch (IOException e) { System.out.println("server: " + e); }
            });

            try (SSLSocket c = (SSLSocket) clientCtx.getSocketFactory().createSocket("localhost", server.getLocalPort())) {
                SSLParameters p = c.getSSLParameters();
                p.setEndpointIdentificationAlgorithm("HTTPS"); // check the hostname, as HttpClient does
                c.setSSLParameters(p);
                c.getOutputStream().write("ping\n".getBytes());
                String reply = new BufferedReader(new InputStreamReader(c.getInputStream())).readLine();
                SSLSession session = c.getSession();
                System.out.println("reply    : " + reply);
                System.out.println("protocol : " + session.getProtocol());
                System.out.println("cipher   : " + session.getCipherSuite());
                System.out.println("peer     : " + ((java.security.cert.X509Certificate) session.getPeerCertificates()[0]).getSubjectX500Principal());
            }
            t.join();
        }
    }
}
