package libsys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The golden master, now in-process: with no static state left, Main.run can be called again and
 * again in one JVM. The approved outputs are the legacy's, re-recorded once after each deliberate
 * bug fix (PR 9 and PR 10 in solution_notes.md) and reviewed as a diff.
 */
class GoldenMasterTest {

    @TempDir
    Path tmp;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"small_01", "small_02", "edge_boundaries", "edge_ties", "medium_1001", "medium_1002",
        "medium_1003"})
    void matchesTheApprovedOutput(String name) throws IOException {
        Path input = tmp.resolve(name + ".csv");
        Files.writeString(input, resource("golden/inputs/" + name + ".csv"));
        String today = Files.readAllLines(input).get(0).replace("# --today ", "").trim();

        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        Main.run(new String[] {"--today", today, input.toString()}, new PrintStream(buf, true, StandardCharsets.UTF_8));

        assertEquals(resource("golden/approved/" + name + ".out"), buf.toString(StandardCharsets.UTF_8));
    }

    static String resource(String path) throws IOException {
        try (InputStream in = GoldenMasterTest.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IOException("missing test resource " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
