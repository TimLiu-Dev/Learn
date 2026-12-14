package libsys;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneOffset;
import libsys.adapters.CommandLine;
import libsys.adapters.FileEventSource;
import libsys.application.BatchService;

/** Composition root: the only place that knows about files, System.out and the real clock. */
public final class Main {

    public static void main(String[] args) {
        long start = System.nanoTime();
        int code = run(args, System.out);
        System.err.println("elapsed " + (System.nanoTime() - start) / 1_000_000 + " ms");
        System.exit(code);
    }

    static int run(String[] args, PrintStream stdout) {
        CommandLine cli;
        try {
            cli = CommandLine.parse(args);
        } catch (CommandLine.Invalid e) {
            stdout.println(e.getMessage());
            return 2;
        }
        Clock clock = cli.today()
                .map(d -> Clock.fixed(d.atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC))
                .orElseGet(Clock::systemDefaultZone);
        FileEventSource source;
        try {
            source = FileEventSource.open(Path.of(cli.file()));
        } catch (IOException e) {
            stdout.println("error: cannot read " + cli.file());
            return 1;
        }
        try {
            return new BatchService(stdout::println, clock).run(source, new File(cli.file()).getName());
        } catch (UncheckedIOException e) {
            stdout.println("error: " + e.getMessage());
            return 1;
        }
    }
}
