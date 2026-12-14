package clinic;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The patient's parser, kept as a test oracle: the hand-written LineParser must accept
 * exactly the same lines and produce exactly the same fields.
 */
final class ReferenceParser {
    private static final Pattern LINE = Pattern.compile(
            "^(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{3}Z) (\\S+) (\\S+) ([A-Z]+) (/\\S*) (\\d{3}) (\\d{1,7}) (\\S+)$");

    private ReferenceParser() {
    }

    /** The fields LineParser also has, as one comparable string; null when the line is malformed. */
    static String parse(String line) {
        Matcher m = LINE.matcher(line);
        if (!m.matches()) return null;
        Instant time;
        try {
            time = Instant.parse(m.group(1));
        } catch (DateTimeParseException e) {
            return null;
        }
        long bytes;
        try {
            bytes = Long.parseLong(m.group(8));
        } catch (NumberFormatException e) {
            bytes = 0;
        }
        return String.join("|", String.valueOf(time.toEpochMilli()), m.group(1), m.group(3), m.group(4), m.group(5),
                String.valueOf(Integer.parseInt(m.group(6))), String.valueOf(Integer.parseInt(m.group(7))),
                String.valueOf(bytes));
    }

    static String fields(LogLine l) {
        return l == null ? null : String.join("|", String.valueOf(l.epochMs()), l.timestamp(), l.user(), l.method(),
                l.path(), String.valueOf(l.status()), String.valueOf(l.latencyMs()), String.valueOf(l.bytes()));
    }

    static String endpointOf(String method, String path) {
        int q = path.indexOf('?');
        String withoutQuery = q < 0 ? path : path.substring(0, q);
        return String.format("%s %s", method, withoutQuery.replaceAll("/[0-9]+(?=/|$)", "/{id}"));
    }
}
