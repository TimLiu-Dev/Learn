package libsys.adapters;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Optional;

/**
 * Driving adapter: parses `--today YYYY-MM-DD <events-file>` exactly as the legacy did.
 * A missing --today means "use the system clock" (the operators' shortcut); tests and the
 * golden master always pass it.
 */
public record CommandLine(String file, Optional<LocalDate> today) {

    public static final String USAGE = "usage: libbatch --today YYYY-MM-DD <events-file>";

    /** Thrown for bad arguments, with the line to print. Exit code 2. */
    public static final class Invalid extends Exception {
        public Invalid(String message) {
            super(message);
        }
    }

    public static CommandLine parse(String[] args) throws Invalid {
        String file = null;
        String todayText = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--today")) {
                todayText = i + 1 < args.length ? args[++i] : "";
            } else if (args[i].startsWith("--")) {
                throw new Invalid(USAGE);
            } else {
                file = args[i];
            }
        }
        if (file == null) {
            throw new Invalid(USAGE);
        }
        if (todayText == null) {
            return new CommandLine(file, Optional.empty());
        }
        try {
            return new CommandLine(file, Optional.of(LocalDate.parse(todayText)));
        } catch (DateTimeParseException e) {
            throw new Invalid("error: bad --today value '" + todayText + "'");
        }
    }
}
