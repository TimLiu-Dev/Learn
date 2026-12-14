package libsys;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Golden master (Feathers: a characterisation test at the edge of the program).
 * Runs the WHOLE program in a fresh JVM, exactly as the batch scheduler would, and compares
 * stdout byte for byte with an output recorded from the legacy. A separate process means the
 * legacy's static state can't leak from one test into the next.
 *
 * This example FAILS on the untouched legacy: the program still reads the system clock in
 * a few places, so its output changes from day to day. Milestone 1 is to make it pass.
 * Then turn it into a parameterised test over every file in golden/inputs.
 */
class GoldenMasterTest {

    @TempDir
    Path tmp;

    @Test
    void small01MatchesTheRecordedOutput() throws Exception {
        assertGolden("small_01");
    }

    void assertGolden(String name) throws Exception {
        // Keep the file name: the program prints it in its header.
        Path input = tmp.resolve(name + ".csv");
        Files.writeString(input, resource("golden/inputs/" + name + ".csv"));
        String today = Files.readAllLines(input).get(0).replace("# --today ", "").trim();
        String expected = resource("golden/legacy/" + name + ".out");

        String actual = runBatch("--today", today, input.toString());

        assertEquals(expected, actual, "stdout of libbatch --today " + today + " " + name + ".csv");
    }

    /** Runs libsys.Main in a child JVM on this test's classpath and returns its stdout. */
    static String runBatch(String... args) throws IOException, InterruptedException {
        String java = ProcessHandle.current().info().command().orElse("java");
        List<String> cmd = new java.util.ArrayList<>(List.of(java, "-Dstdout.encoding=UTF-8",
                "-cp", System.getProperty("java.class.path"), "libsys.Main"));
        cmd.addAll(List.of(args));
        Process p = new ProcessBuilder(cmd).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        p.waitFor();
        return out;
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
