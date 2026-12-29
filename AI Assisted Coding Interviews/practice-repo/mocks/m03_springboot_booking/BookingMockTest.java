import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class BookingMockTest {
    public static void main(String[] args) {
        BookingService svc = new BookingService();
        int passed = 0, failed = 0;

        List<BookingService.Booking> original = new ArrayList<>(List.of(
            new BookingService.Booking("late", 12, 14),
            new BookingService.Booking("early", 9, 10)
        ));

        // Test 1: Adjacent [9,10) and [10,12) should NOT conflict
        var adj = svc.findConflicts(original, new BookingService.Booking("cand", 10, 12));
        if (adj.isEmpty()) { passed++; System.out.println("PASS: adjacent slots do not conflict"); }
        else { failed++; System.out.println("FAIL: adjacent slots falsely conflicted -> " + adj); }

        // Test 2: Input list order must NOT be mutated
        if ("late".equals(original.get(0).id())) { passed++; System.out.println("PASS: caller list not mutated"); }
        else { failed++; System.out.println("FAIL: caller list was mutated -> " + original); }

        // Test 3: BigDecimal scale comparison
        if (svc.pricesMatch(new BigDecimal("10.0"), new BigDecimal("10.00"))) { passed++; System.out.println("PASS: BigDecimal compares numeric value"); }
        else { failed++; System.out.println("FAIL: BigDecimal 10.0 != 10.00 (used .equals?)"); }

        // Test 4: Coupon integer floor math
        if (svc.applyCouponCents(1999, 15, 1000) == 1700) { passed++; System.out.println("PASS: integer coupon math"); }
        else { failed++; System.out.println("FAIL: coupon math wrong"); }

        System.out.printf("Summary: %d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }
}
