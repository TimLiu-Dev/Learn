package libsys.application;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import libsys.application.Command.ReportKind;
import libsys.domain.Rejection;

/** Turns fields into a Command, rejecting lines whose shape is wrong. Checks run in the legacy's order. */
final class CommandParser {

    private CommandParser() {
    }

    static Command parse(List<String> f, LocalDate today) {
        if (f.size() < 2) {
            throw new Rejection("missing fields");
        }
        LocalDate day = date(f.get(0));
        if (day.isAfter(today)) {
            throw new Rejection("future date " + day);
        }
        String name = f.get(1).toUpperCase(); // legacy: default locale, pinned by the golden master
        return switch (name) {
            case "JOIN" -> new Command.Join(day, need(f, 5).get(2), f.get(3), f.get(4));
            case "BORROW" -> new Command.Borrow(day, need(f, 4).get(2), f.get(3), f.size() > 4 ? f.get(4) : "?");
            case "RETURN" -> new Command.Return(day, need(f, 4).get(2), f.get(3));
            case "LOST" -> new Command.Lost(day, need(f, 4).get(2), f.get(3));
            case "RENEW" -> new Command.Renew(day, need(f, 4).get(2), f.get(3));
            case "PAY" -> new Command.Pay(day, need(f, 4).get(2), f.get(3));
            case "WAIVE" -> new Command.Waive(day, need(f, 4).get(2), f.get(3));
            case "UPGRADE" -> new Command.Upgrade(day, need(f, 4).get(2), f.get(3));
            case "LEAVE" -> new Command.Leave(day, need(f, 3).get(2));
            case "STATEMENT" -> new Command.Statement(day, need(f, 3).get(2));
            case "BILL" -> new Command.Bill(day);
            case "REPORT" -> new Command.Report(day, reportKind(need(f, 3).get(2)));
            default -> throw new Rejection("unknown command '" + name + "'");
        };
    }

    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new Rejection("bad date '" + text + "'");
        }
    }

    private static List<String> need(List<String> f, int count) {
        if (f.size() < count) {
            throw new Rejection("missing fields");
        }
        return f;
    }

    private static ReportKind reportKind(String text) {
        try {
            return ReportKind.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new Rejection("unknown report '" + text + "'");
        }
    }
}
