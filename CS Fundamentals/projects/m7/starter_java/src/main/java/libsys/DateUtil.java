package libsys;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

public class DateUtil {

    public static final SimpleDateFormat SDF = new SimpleDateFormat("yyyy-MM-dd");

    /** Parses yyyy-MM-dd. Returns null if bad. */
    public static LocalDate parse(String s) {
        try {
            return LocalDate.parse(s);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static String fmt(LocalDate d) {
        return d.toString();
    }

    public static long daysBetween(LocalDate a, LocalDate b) {
        return ChronoUnit.DAYS.between(a, b);
    }

    public static String month(LocalDate d) {
        return d.toString().substring(0, 7);
    }

    public static String addDays(String date, int days) {
        return parse(date).plusDays(days).toString();
    }
}
