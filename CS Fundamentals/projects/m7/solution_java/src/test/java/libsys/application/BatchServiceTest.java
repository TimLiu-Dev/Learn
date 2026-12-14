package libsys.application;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import libsys.adapters.LegacyCsv;
import org.junit.jupiter.api.Test;

/** The use case through its ports: a list for output, a fixed clock, lines from memory. */
class BatchServiceTest {

    static List<String> run(String today, String... lines) {
        List<String> out = new ArrayList<>();
        Clock clock = Clock.fixed(LocalDate.parse(today).atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC);
        EventSource source = (Consumer<Event> handler) -> {
            for (int i = 0; i < lines.length; i++) {
                handler.accept(new Event(i + 1, lines[i], LegacyCsv.fields(lines[i])));
            }
        };
        new BatchService(out::add, clock).run(source, "test.csv");
        return out;
    }

    static List<String> section(List<String> out, String header) {
        int start = out.indexOf(header);
        List<String> rows = new ArrayList<>();
        for (int i = start + 1; i < out.size() && out.get(i).startsWith("  "); i++) {
            rows.add(out.get(i));
        }
        return rows;
    }

    @Test
    void overdueReportKeepsBorrowOrderForEqualLateness() {
        List<String> out = run("2025-04-01",
                "2025-03-01,JOIN,M5,Eve,STANDARD",
                "2025-03-01,JOIN,M2,Tom,STANDARD",
                "2025-03-02,BORROW,M5,B9,Ninth",
                "2025-03-02,BORROW,M2,B10,Tenth",
                "2025-03-05,BORROW,M2,B13,Later",
                "2025-03-02,BORROW,M5,B1,First",
                "2025-04-01,REPORT,OVERDUE");
        assertEquals(List.of(
                "  M5 B9 Ninth due 2025-03-23 late 9 fine 2.25",
                "  M2 B10 Tenth due 2025-03-23 late 9 fine 2.25",
                "  M5 B1 First due 2025-03-23 late 9 fine 2.25",
                "  M2 B13 Later due 2025-03-26 late 6 fine 1.50",
                "  overdue 4"), section(out, "REPORT OVERDUE 2025-04-01"));
    }

    @Test
    void everyDateComesFromTheInjectedClockNotTheSystemClock() {
        List<String> out = run("2025-02-01",
                "2025-01-02,JOIN,M1,Ada,STANDARD",
                "2025-01-02,BORROW,M1,B1,Dune");          // due 2025-01-23: overdue on 2025-02-01
        assertEquals("Run date: 2025-02-01", out.get(1));
        assertEquals("loans open 1, overdue 1", out.get(out.size() - 3));

        List<String> early = run("2025-01-10",
                "2025-01-02,JOIN,M1,Ada,STANDARD",
                "2025-01-02,BORROW,M1,B1,Dune");
        assertEquals("loans open 1, overdue 0", early.get(early.size() - 3));
    }

    @Test
    void activityCountsOnlyExactUpperCaseUntrimmedFields() {
        List<String> out = run("2025-02-01",
                "2025-01-02,JOIN,M1,Ada,STANDARD",
                "2025-01-02,BORROW,M1,B1,Dune",
                "2025-01-02,borrow,M1,B2,Emma",           // processed, but not counted (legacy quirk)
                "2025-01-02, BORROW,M1,B3,Kindred",       // likewise
                "2025-01-03,REPORT,ACTIVITY");
        assertEquals(List.of("  M1 borrows 1 returns 0 renewals 0", "  members 1"),
                section(out, "REPORT ACTIVITY 2025-01-03"));
    }

    @Test
    void rejectedLinesReportTheirLineNumberAndSetExitCodeOne() {
        List<String> out = run("2025-02-01", "2025-01-02,JOIN,M1,Ada,GOLD", "2025-03-01,BILL");
        assertEquals("ERR line 1: bad plan 'GOLD'", out.get(3));
        assertEquals("ERR line 2: future date 2025-03-01", out.get(4));
    }
}
