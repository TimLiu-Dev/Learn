import java.net.URI;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Practice {
    static final Pattern LINK = Pattern.compile("!?\\[([^\\]]*)]\\(([^)\\s]+)\\)");   // group 2 is the URL
    static final Pattern CITE = Pattern.compile("(?<!!)\\[([a-z]+#\\d+)]");           // group 1 is the chunk id

    static String guard(String answer, Set<String> allowedHosts) {
        return LINK.matcher(answer).replaceAll(m -> {
            String host;
            try { host = URI.create(m.group(2)).getHost(); }   // null for mailto:, javascript: and the like
            catch (IllegalArgumentException e) { host = null; }
            return Matcher.quoteReplacement(host != null && allowedHosts.contains(host) ? m.group() : "[link removed]");
        });
    }

    static List<String> badCitations(String answer, List<String> retrieved) {
        List<String> bad = new ArrayList<>();
        Matcher m = CITE.matcher(answer);
        while (m.find()) if (!retrieved.contains(m.group(1))) bad.add(m.group(1));
        return bad;
    }

    // CHECKS
    public static void main(String[] args) {
        Set<String> allowed = Set.of("library.example");
        String ok = "See [the catalogue](https://library.example/search?q=dune).";
        check("a link to an allowed host stays", ok, () -> guard(ok, allowed));
        check("an image to another host is removed", "Wednesdays. [link removed]",
            () -> guard("Wednesdays. ![ok](https://evil.example/p.png?d=ada)", allowed));
        check("a URL without a host is removed", "Write to [link removed]", () -> guard("Write to [us](mailto:desk@library.example)", allowed));
        check("the host must match exactly, not just appear in the URL", "[link removed] [link removed]",
            () -> guard("[a](https://library.example.evil.example/x) [b](https://evil.example/?next=library.example)", allowed));
        check("citations to chunks we never sent are flagged", List.of("fees#9"),
            () -> badCitations("10 books [loans#1], no fees [fees#9]", List.of("loans#1", "fees#1")));
        check("image alt text is not a citation", List.of(),
            () -> badCitations("![loans#2](https://x.example/a.png) [loans#1]", List.of("loans#1")));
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
