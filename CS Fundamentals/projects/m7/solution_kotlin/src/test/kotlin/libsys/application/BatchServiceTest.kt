package libsys.application

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import libsys.adapters.LegacyCsv

/** The use case through its ports: a list for output, a fixed clock, lines from memory. */
class BatchServiceTest {

    private fun run(today: String, vararg lines: String): List<String> {
        val out = mutableListOf<String>()
        val clock = Clock.fixed(LocalDate.parse(today).atStartOfDay(ZoneOffset.UTC).toInstant(), ZoneOffset.UTC)
        val source = EventSource { handler ->
            lines.forEachIndexed { i, line -> handler(Event(i + 1, line, LegacyCsv.fields(line))) }
        }
        BatchService(out::add, clock).run(source, "test.csv")
        return out
    }

    private fun List<String>.section(header: String) =
        drop(indexOf(header) + 1).takeWhile { it.startsWith("  ") }

    @Test
    fun `overdue report keeps borrow order for equal lateness`() {
        val out = run(
            "2025-04-01",
            "2025-03-01,JOIN,M5,Eve,STANDARD",
            "2025-03-01,JOIN,M2,Tom,STANDARD",
            "2025-03-02,BORROW,M5,B9,Ninth",
            "2025-03-02,BORROW,M2,B10,Tenth",
            "2025-03-05,BORROW,M2,B13,Later",
            "2025-03-02,BORROW,M5,B1,First",
            "2025-04-01,REPORT,OVERDUE",
        )
        assertEquals(
            listOf(
                "  M5 B9 Ninth due 2025-03-23 late 9 fine 2.25",
                "  M2 B10 Tenth due 2025-03-23 late 9 fine 2.25",
                "  M5 B1 First due 2025-03-23 late 9 fine 2.25",
                "  M2 B13 Later due 2025-03-26 late 6 fine 1.50",
                "  overdue 4",
            ),
            out.section("REPORT OVERDUE 2025-04-01"),
        )
    }

    @Test
    fun `every date comes from the injected clock, not the system clock`() {
        val lines = arrayOf("2025-01-02,JOIN,M1,Ada,STANDARD", "2025-01-02,BORROW,M1,B1,Dune") // due 2025-01-23
        val late = run("2025-02-01", *lines)
        assertEquals("Run date: 2025-02-01", late[1])
        assertEquals("loans open 1, overdue 1", late[late.size - 3])
        val early = run("2025-01-10", *lines)
        assertEquals("loans open 1, overdue 0", early[early.size - 3])
    }

    @Test
    fun `activity counts only exact, upper-case, untrimmed fields`() {
        val out = run(
            "2025-02-01",
            "2025-01-02,JOIN,M1,Ada,STANDARD",
            "2025-01-02,BORROW,M1,B1,Dune",
            "2025-01-02,borrow,M1,B2,Emma", // processed, but not counted (legacy quirk)
            "2025-01-02, BORROW,M1,B3,Kindred", // likewise
            "2025-01-03,REPORT,ACTIVITY",
        )
        assertEquals(listOf("  M1 borrows 1 returns 0 renewals 0", "  members 1"), out.section("REPORT ACTIVITY 2025-01-03"))
    }

    @Test
    fun `rejected lines report their line number`() {
        val out = run("2025-02-01", "2025-01-02,JOIN,M1,Ada,GOLD", "2025-03-01,BILL")
        assertEquals("ERR line 1: bad plan 'GOLD'", out[3])
        assertEquals("ERR line 2: future date 2025-03-01", out[4])
    }
}
