package clinic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AnalyzerTest {
    private static String line(String time, String user, String path, int latency) {
        return "2026-03-02T" + time + ".000Z 10.0.0.1 " + user + " GET " + path + " 200 " + latency + " 10";
    }

    @Test
    void nearestRankPercentileIncludingWhenPTimesNIsAMultipleOf100() {
        assertEquals(10, Analyzer.percentile(new int[] {10, 20}, 50));
        assertEquals(30, Analyzer.percentile(new int[] {10, 20, 30, 40, 50}, 50));
        assertEquals(50, Analyzer.percentile(new int[] {10, 20, 30, 40, 50}, 95));
    }

    @Test
    void sessionsCompareWithThePreviousRequestInFileOrderAndExactly30MinutesIsTheSameSession() {
        Analyzer a = new Analyzer();
        for (String l : List.of(
                line("10:00:00", "u1", "/a", 1), line("09:00:00", "u1", "/a", 1), line("09:20:00", "u1", "/a", 1),
                line("08:00:00", "u2", "/a", 1), line("08:30:00", "u2", "/a", 1), line("09:00:01", "u2", "/a", 1))) {
            a.add(l);
        }
        Stats stats = a.finish();

        assertEquals(List.of(Map.entry("u2", 2), Map.entry("u1", 1)),
                stats.topUsers().stream().map(e -> Map.entry(e.getKey(), e.getValue())).toList());
        assertEquals("2026-03-02T08:00:00.000Z", stats.firstTimestamp());
    }

    @Test
    void equalLatenciesKeepFileOrderInTheSlowestList() {
        Analyzer a = new Analyzer();
        for (int i = 0; i < 12; i++) a.add(line(String.format("10:%02d:00", i), "u1", "/p" + i, 500));
        a.add(line("11:00:00", "u1", "/slow", 900));

        assertEquals(List.of(13, 1, 2, 3, 4, 5, 6, 7, 8, 9),
                a.finish().slowest().stream().map(SlowRequest::lineNo).toList());
    }

    @Test
    void endpointsWithEqualCountsSortByName() {
        Analyzer a = new Analyzer();
        for (String p : List.of("/zeta", "/alpha", "/mid")) a.add(line("10:00:00", "u1", p, 5));

        assertEquals(List.of("GET /alpha", "GET /mid", "GET /zeta"),
                a.finish().endpoints().stream().map(EndpointStats::endpoint).toList());
    }
}
