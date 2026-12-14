package clinic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/** Differential tests: the fast parser against the patient's regex parser. */
class LineParserTest {
    private static final List<String> VALID = List.of(
            "2026-03-02T10:00:00.250Z 10.0.0.1 u0001 GET /api/orders/42?x=1 200 87 5120",
            "2026-03-02T23:59:59.999Z 10.0.0.2 - DELETE /api/cart/7/items/9 204 30 -",
            "2028-02-29T00:00:00.000Z 10.0.0.3 u0003 POST / 201 1234567 +42");

    private static void assertSameAsReference(String line) {
        assertEquals(ReferenceParser.parse(line), ReferenceParser.fields(new LineParser().parse(line)),
                "line: \"" + line + "\"");
    }

    @Test
    void acceptsAndRejectsExactlyWhatTheRegexDoesOnTheProvidedLogs() throws IOException {
        List<File> logs = new ArrayList<>(Arrays.asList(new File("data/edge").listFiles()));
        logs.add(new File("data/small.log"));
        for (File log : logs) {
            for (String line : Files.readAllLines(log.toPath())) assertSameAsReference(line);
        }
    }

    @Test
    void agreesWithTheRegexOn50000RandomlyDamagedLines() {
        Random random = new Random(42);
        String alphabet = " \t\u000B\f-:.TZ/?0123456789AZaz+";
        for (int n = 0; n < 50_000; n++) {
            StringBuilder chars = new StringBuilder(VALID.get(random.nextInt(VALID.size())));
            int edits = 1 + random.nextInt(3);
            for (int e = 0; e < edits; e++) {
                int i = random.nextInt(chars.length());
                switch (random.nextInt(3)) {
                    case 0 -> chars.deleteCharAt(i);
                    case 1 -> chars.insert(i, alphabet.charAt(random.nextInt(alphabet.length())));
                    default -> chars.setCharAt(i, alphabet.charAt(random.nextInt(alphabet.length())));
                }
            }
            assertSameAsReference(chars.toString());
        }
    }

    @Test
    void impossibleDatesAndTimesAreMalformedAsInstantParseSays() {
        assertSameAsReference("2026-02-30T10:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1");
        assertSameAsReference("2026-03-02T25:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1");
        assertSameAsReference("2026-03-02T23:59:60.000Z 10.0.0.1 u0001 GET /a 200 1 1");
        assertSameAsReference("2026-03-02T24:00:00.000Z 10.0.0.1 u0001 GET /a 200 1 1");
    }

    @Test
    void endpointsMatchTheRegexReplacement() {
        for (String p : List.of("/", "/123", "/a/123/", "/a/12b", "/a//7", "/s?id=/123", "/v2/9/x/0007?q",
                "/static/app.3f9a2c1e.js")) {
            assertEquals(ReferenceParser.endpointOf("GET", p), Endpoints.endpointOf("GET", p), "path " + p);
        }
    }
}
