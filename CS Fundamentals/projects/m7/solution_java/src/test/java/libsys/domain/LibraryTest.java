package libsys.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LibraryTest {

    static final LocalDate JAN_2 = LocalDate.of(2025, 1, 2);
    final Library library = new Library();

    static void assertRejected(String reason, Runnable action) {
        assertEquals(reason, assertThrows(Rejection.class, action::run).getMessage());
    }

    @Test
    void borrowChecksRunInTheLegacyOrder() {
        library.join("S1", "Stu Dent", "student", JAN_2);
        library.borrow("S1", "B1", "One", JAN_2);
        library.borrow("S1", "B2", "Two", JAN_2);
        library.borrow("S1", "B3", "Three", JAN_2);
        assertRejected("no such member X9", () -> library.borrow("X9", "B4", "Four", JAN_2));
        assertRejected("limit reached S1 3", () -> library.borrow("S1", "B1", "Again", JAN_2)); // limit before "on loan"
    }

    @Test
    void returningOnTheDueDateIsFreeAndTheDayAfterCostsOneDay() {
        library.join("M1", "Ada", "STANDARD", JAN_2);
        library.borrow("M1", "B1", "On the day", JAN_2);
        library.borrow("M1", "B2", "Day after", JAN_2);
        LocalDate due = JAN_2.plusDays(21);
        assertEquals(Money.ZERO, library.giveBack("M1", "B1", due).fine());
        Library.Returned late = library.giveBack("M1", "B2", due.plusDays(1));
        assertEquals(1, late.daysLate());
        assertEquals(Money.ofCents(25), late.fine());
    }

    @Test
    void renewingOnTheDueDateIsAllowedButNotTheDayAfter() {
        library.join("M1", "Ada", "STANDARD", JAN_2);
        library.borrow("M1", "B1", "Dune", JAN_2);
        LocalDate due = JAN_2.plusDays(21);
        assertEquals(due.plusDays(21), library.renew("M1", "B1", due).due());
        assertRejected("overdue B1", () -> library.renew("M1", "B1", due.plusDays(22)));
    }

    @Test
    void familiesRenewThreeTimesEveryoneElseTwice() {
        library.join("F1", "Fam", "FAMILY", JAN_2);
        library.join("M1", "Ada", "STANDARD", JAN_2);
        library.borrow("F1", "B1", "Dune", JAN_2);
        library.borrow("M1", "B2", "Emma", JAN_2);
        for (int i = 0; i < 3; i++) {
            library.renew("F1", "B1", JAN_2);
        }
        assertRejected("renew limit B1 3", () -> library.renew("F1", "B1", JAN_2));
        library.renew("M1", "B2", JAN_2);
        library.renew("M1", "B2", JAN_2);
        assertRejected("renew limit B2 2", () -> library.renew("M1", "B2", JAN_2));
    }

    @Test
    void paymentReinstatesButAWaiverDoesNot() {
        library.join("P1", "Pat", "STANDARD", JAN_2);
        library.borrow("P1", "B1", "Gone", JAN_2);
        library.reportLost("P1", "B1", JAN_2);                   // 20.00 + first month
        library.bill(LocalDate.of(2025, 2, 28));                 // > 25.00: suspended
        Member pat = library.member("P1");
        assertTrue(pat.isSuspended());
        library.waive("P1", "100");
        assertEquals(Money.ZERO, pat.balance());
        assertTrue(pat.isSuspended(), "WAIVE never lifts a suspension");
        assertTrue(library.pay("P1", "0.01").reinstated());
        assertFalse(pat.isSuspended());
    }

    @Test
    void billingSkipsMembersWhoJoinedThatMonthAndRefusesASecondRun() {
        library.join("M1", "Ada", "STANDARD", JAN_2);
        library.join("M2", "Bob", "STANDARD", LocalDate.of(2025, 2, 10));
        Library.BillingRun run = library.bill(LocalDate.of(2025, 2, 28));
        assertEquals(1, run.bills().size());
        assertEquals("M1", run.bills().get(0).member().id());
        assertRejected("already billed 2025-02", () -> library.bill(LocalDate.of(2025, 2, 28)));
    }

    @Test
    void payParsesTheAmountExactly() {
        library.join("M1", "Ada", "STANDARD", LocalDate.of(2025, 1, 1)); // owes 4.99
        assertEquals(Money.ofCents(435), library.pay("M1", "4.35").amount());
        assertEquals(Money.ofCents(64), library.member("M1").balance());
        assertRejected("bad amount '0.00'", () -> library.pay("M1", "0.00"));
    }
}
