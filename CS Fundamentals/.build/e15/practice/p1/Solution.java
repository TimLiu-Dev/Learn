import java.util.*;

public class Practice {
    // A certificate, reduced to what a validator checks. A real validator also verifies each
    // signature with the issuer's public key; here "issued by" is just issuer == next.subject().
    // names: the Subject Alternative Names; notAfter: last valid day; isCa: basicConstraints cA=true
    record Cert(String subject, String issuer, List<String> names, int notAfter, boolean isCa) { }

    // Does one certificate name (maybe a wildcard) cover this host name?
    static boolean nameMatches(String pattern, String host) {
        String[] p = pattern.toLowerCase(Locale.ROOT).split("\\.");
        String[] h = host.toLowerCase(Locale.ROOT).split("\\.");
        if (p.length != h.length) return false;                  // * stands for exactly one label
        for (int i = 1; i < p.length; i++) {
            if (p[i].contains("*")) return false;                // a wildcard anywhere else is invalid
            if (!p[i].equals(h[i])) return false;
        }
        return p[0].equals("*") || p[0].equals(h[0]);
    }

    // chain.get(0) is the server's own (leaf) certificate; each later one should have issued the one before it.
    // anchors: the subjects of the root CAs this client trusts.
    static String validate(List<Cert> chain, Set<String> anchors, int today, String host) {
        for (int i = 0; i < chain.size(); i++) {
            Cert cert = chain.get(i);
            if (today > cert.notAfter()) return "EXPIRED";
            if (i > 0) {
                if (!chain.get(i - 1).issuer().equals(cert.subject())) return "BROKEN_CHAIN";
                if (!cert.isCa()) return "NOT_A_CA";
            }
        }
        if (!anchors.contains(chain.get(chain.size() - 1).issuer())) return "UNTRUSTED";
        if (chain.get(0).names().stream().noneMatch(n -> nameMatches(n, host))) return "WRONG_HOST";
        return "OK";
    }

    // CHECKS
    public static void main(String[] args) {
        Cert root = new Cert("Root CA", "Root CA", List.of(), 900, true);
        Cert inter = new Cert("Issuing CA", "Root CA", List.of(), 500, true);
        Cert leaf = new Cert("shop", "Issuing CA", List.of("shop.example.com", "*.shop.example.com"), 100, false);
        Set<String> anchors = Set.of("Root CA");
        String host = "shop.example.com";

        check("a good chain to a trusted root is OK", "OK", () -> validate(List.of(leaf, inter, root), anchors, 50, host));
        check("the root may be left out", "OK", () -> validate(List.of(leaf, inter), anchors, 50, host));
        check("a server that forgets its intermediate is untrusted", "UNTRUSTED", () -> validate(List.of(leaf), anchors, 50, host));
        check("a self-signed impostor is untrusted", "UNTRUSTED",
                () -> validate(List.of(new Cert("shop", "shop", List.of(host), 100, false)), anchors, 50, host));
        check("an expired leaf is caught", "EXPIRED", () -> validate(List.of(leaf, inter, root), anchors, 101, host));
        check("a broken link is caught", "BROKEN_CHAIN",
                () -> validate(List.of(leaf, new Cert("Other CA", "Root CA", List.of(), 500, true), root), anchors, 50, host));
        check("a leaf can't issue certificates", "NOT_A_CA",
                () -> validate(List.of(leaf, new Cert("Issuing CA", "Root CA", List.of(), 500, false), root), anchors, 50, host));
        check("a wildcard name covers one more label", "OK", () -> validate(List.of(leaf, inter), anchors, 50, "api.shop.example.com"));
        check("an IP address is not the host name", "WRONG_HOST", () -> validate(List.of(leaf, inter), anchors, 50, "127.0.0.1"));
        check("wildcard: one label, any case", true, () -> nameMatches("*.Example.COM", "API.example.com"));
        check("wildcard: not the bare domain", false, () -> nameMatches("*.example.com", "example.com"));
        check("wildcard: not two labels", false, () -> nameMatches("*.example.com", "a.b.example.com"));
        check("wildcard: only the left-most label", false, () -> nameMatches("api.*.com", "api.example.com"));
    }

    interface Check { Object get() throws Exception; }

    static void check(String name, Object expected, Check actual) {
        try {
            Object got = actual.get();
            System.out.println(Objects.equals(expected, got) ? "PASS " + name : "FAIL " + name + ": expected <" + expected + "> but was <" + got + ">");
        } catch (Exception e) {
            System.out.println("FAIL " + name + ": threw " + e);
        }
    }
    // END CHECKS
}
