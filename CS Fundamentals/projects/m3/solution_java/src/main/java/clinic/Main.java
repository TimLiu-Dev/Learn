package clinic;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * logreport: reads an access log and prints a traffic report.
 *
 *   logreport access.log
 *
 * Same output, byte for byte, as the original; see the FIX comments for what changed.
 *
 * Measured (Apple M5 Max, JDK 26.0.1, the checker's 1,000,000-line log, median of 3 after a
 * warm-up): patient 34.7 s, this version 0.38 s. The Java patient's profile had the same
 * shape as the Kotlin one (LinkedList.node 73%, distinctUsers 14%), so the per-fix gains are
 * the ones measured step by step on the Kotlin version and noted in each FIX comment.
 */
public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: logreport <access.log>");
            System.exit(2);
        }
        File file = new File(args[0]);
        if (!file.isFile() || !file.canRead()) {
            System.err.println("error: cannot read " + args[0]);
            System.exit(2);
        }

        System.out.print(runReport(file));
    }

    /** The whole program minus argument checking: the seam the golden tests call. */
    public static String runReport(File file) throws IOException {
        Analyzer analyzer = new Analyzer();
        // FIX (I/O, 5.7 s -> 4.5 s): a 64 KiB BufferedReader and readLine() instead of read()
        // per char plus `line += ch`, which copied every line once per character. Lines are now streamed:
        // nothing keeps the whole file in memory.
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8), 1 << 16)) {
            String line;
            while ((line = reader.readLine()) != null) {
                analyzer.add(line);
            }
        }
        return new ReportWriter().render(analyzer.finish());
    }
}
