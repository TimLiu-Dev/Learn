package clinic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PercentileTest {

    @Test
    void nearestRankPicksTheValueAtRankCeilOfPTimesNOver100() {
        List<Integer> values = List.of(50, 10, 40, 20, 30); // sorted: 10 20 30 40 50

        assertEquals(30, Analyzer.percentile(values, 50)); // rank ceil(2.5) = 3
        assertEquals(50, Analyzer.percentile(values, 95)); // rank ceil(4.75) = 5
    }

    @Test
    void whenPTimesNIsAMultipleOf100TheRankIsExact() {
        assertEquals(10, Analyzer.percentile(List.of(20, 10), 50)); // rank 1, not 2
    }
}
