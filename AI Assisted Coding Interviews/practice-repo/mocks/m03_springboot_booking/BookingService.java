import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * M03 Starter — intentionally contains 3 classic AI-generated bugs to audit and fix!
 * Run tests: javac *.java && java BookingMockTest
 */
public class BookingService {
    public record Booking(String id, long startEpoch, long endEpoch) {}

    public List<Booking> findConflicts(List<Booking> existing, Booking candidate) {
        // BUG 1: mutates caller's list in place!
        existing.sort(Comparator.comparingLong(Booking::startEpoch));
        // BUG 2: closed <= / >= falsely flags touching back-to-back bookings!
        return existing.stream()
                .filter(b -> candidate.startEpoch() <= b.endEpoch() && candidate.endEpoch() >= b.startEpoch())
                .toList();
    }

    public boolean pricesMatch(BigDecimal expected, BigDecimal actual) {
        // BUG 3: BigDecimal.equals() checks scale (10.0 != 10.00)!
        return expected.equals(actual);
    }

    public long applyCouponCents(long subtotalCents, int pctOff, long maxOffCents) {
        if (subtotalCents < 0 || pctOff < 0 || pctOff > 100 || maxOffCents < 0) {
            throw new IllegalArgumentException("Invalid coupon inputs");
        }
        long raw = (subtotalCents * pctOff) / 100;
        long discount = Math.min(raw, Math.min(maxOffCents, subtotalCents));
        return subtotalCents - discount;
    }
}
