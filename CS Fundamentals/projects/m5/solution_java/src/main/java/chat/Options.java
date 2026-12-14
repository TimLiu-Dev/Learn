package chat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public record Options(int tcpPort, int httpPort, Path usersFile, Duration tokenTtl, Duration idleTimeout, int maxQueue) {
    public static final String USAGE =
        "usage: chat --tcp-port P --http-port Q --users FILE [--token-ttl SECONDS] [--idle-timeout SECONDS] [--max-queue N]";

    private static final Set<String> FLAGS =
        Set.of("--tcp-port", "--http-port", "--users", "--token-ttl", "--idle-timeout", "--max-queue");

    public static Options parse(String[] args) throws UsageError {
        Map<String, String> values = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            String flag = args[i];
            if (!FLAGS.contains(flag)) throw new UsageError("unknown option '" + flag + "'");
            if (i + 1 >= args.length) throw new UsageError(flag + " needs a value");
            values.put(flag, args[i + 1]);
        }
        String users = values.get("--users");
        if (users == null) throw new UsageError("--users is required");
        return new Options(
            number(values, "--tcp-port", 0, 65535, null),
            number(values, "--http-port", 0, 65535, null),
            Path.of(users),
            Duration.ofSeconds(number(values, "--token-ttl", 1, 86_400, 3600)),
            Duration.ofSeconds(number(values, "--idle-timeout", 1, 86_400, 300)),
            number(values, "--max-queue", 1, 1_000_000, 1024));
    }

    private static int number(Map<String, String> values, String flag, int min, int max, Integer fallback)
            throws UsageError {
        String raw = values.get(flag);
        if (raw == null) {
            if (fallback == null) throw new UsageError(flag + " is required");
            return fallback;
        }
        try {
            int n = Integer.parseInt(raw);
            if (n >= min && n <= max) return n;
        } catch (NumberFormatException ignored) {
            // fall through to the error below
        }
        throw new UsageError(flag + " must be a number in " + min + ".." + max + ", got '" + raw + "'");
    }
}
