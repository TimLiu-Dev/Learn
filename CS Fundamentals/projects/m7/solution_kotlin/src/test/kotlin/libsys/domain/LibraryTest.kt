package libsys.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LibraryTest {
    private val jan2 = LocalDate.of(2025, 1, 2)
    private val library = Library()

    private fun assertRejected(reason: String, action: () -> Unit) =
        assertEquals(reason, assertFailsWith<Rejection> { action() }.message)

    @Test
    fun `borrow checks run in the legacy order`() {
        library.join("S1", "Stu Dent", "student", jan2)
        listOf("B1", "B2", "B3").forEach { library.borrow("S1", it, it, jan2) }
        assertRejected("no such member X9") { library.borrow("X9", "B4", "Four", jan2) }
        assertRejected("limit reached S1 3") { library.borrow("S1", "B1", "Again", jan2) } // limit before "on loan"
    }

    @Test
    fun `returning on the due date is free and the day after costs one day`() {
        library.join("M1", "Ada", "STANDARD", jan2)
        library.borrow("M1", "B1", "On the day", jan2)
        library.borrow("M1", "B2", "Day after", jan2)
        val due = jan2.plusDays(21)
        assertEquals(Money.ZERO, library.giveBack("M1", "B1", due).fine)
        val late = library.giveBack("M1", "B2", due.plusDays(1))
        assertEquals(1, late.daysLate)
        assertEquals(Money(25), late.fine)
    }

    @Test
    fun `renewing on the due date is allowed but not the day after`() {
        library.join("M1", "Ada", "STANDARD", jan2)
        library.borrow("M1", "B1", "Dune", jan2)
        val due = jan2.plusDays(21)
        assertEquals(due.plusDays(21), library.renew("M1", "B1", due).due)
        assertRejected("overdue B1") { library.renew("M1", "B1", due.plusDays(22)) }
    }

    @Test
    fun `families renew three times, everyone else twice`() {
        library.join("F1", "Fam", "FAMILY", jan2)
        library.join("M1", "Ada", "STANDARD", jan2)
        library.borrow("F1", "B1", "Dune", jan2)
        library.borrow("M1", "B2", "Emma", jan2)
        repeat(3) { library.renew("F1", "B1", jan2) }
        assertRejected("renew limit B1 3") { library.renew("F1", "B1", jan2) }
        repeat(2) { library.renew("M1", "B2", jan2) }
        assertRejected("renew limit B2 2") { library.renew("M1", "B2", jan2) }
    }

    @Test
    fun `payment reinstates but a waiver does not`() {
        library.join("P1", "Pat", "STANDARD", jan2)
        library.borrow("P1", "B1", "Gone", jan2)
        library.reportLost("P1", "B1", jan2)
        library.bill(LocalDate.of(2025, 2, 28))
        val pat = library.member("P1")
        assertTrue(pat.isSuspended)
        library.waive("P1", "100")
        assertEquals(Money.ZERO, pat.balance)
        assertTrue(pat.isSuspended, "WAIVE never lifts a suspension")
        assertTrue(library.pay("P1", "0.01").reinstated)
        assertFalse(pat.isSuspended)
    }

    @Test
    fun `billing skips members who joined that month and refuses a second run`() {
        library.join("M1", "Ada", "STANDARD", jan2)
        library.join("M2", "Bob", "STANDARD", LocalDate.of(2025, 2, 10))
        val run = library.bill(LocalDate.of(2025, 2, 28))
        assertEquals(listOf("M1"), run.bills.map { it.member.id })
        assertRejected("already billed 2025-02") { library.bill(LocalDate.of(2025, 2, 28)) }
    }

    @Test
    fun `pay parses the amount exactly`() {
        library.join("M1", "Ada", "STANDARD", LocalDate.of(2025, 1, 1))
        assertEquals(Money(435), library.pay("M1", "4.35").amount)
        assertEquals(Money(64), library.member("M1").balance)
        assertRejected("bad amount '0.00'") { library.pay("M1", "0.00") }
    }
}
