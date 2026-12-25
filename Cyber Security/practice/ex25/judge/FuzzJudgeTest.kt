package ex25

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTimeoutPreemptively
import org.junit.jupiter.api.Test
import java.time.Duration
import kotlin.random.Random

/** A very small fuzzer. It takes good examples, breaks them at random, and checks what must always be true. */
class FuzzJudgeTest {
    private val seed = System.getProperty("seed")?.toLong() ?: 20261224L
    private val random = Random(seed)
    private val pieces = listOf("0", "9", "12", "99999999999999999999", ".", ",", "-", "+", " ", "\"", "\"\"", "\n", "e5", "0x1", "NaN", "\u0000", "\u0663", "é", "")
    private val good = listOf("12.50", "12,5", " 7 ", "1250", "0", "a,b", "\"a,b\",c")

    private fun mutate(text: String): String {
        var t = text
        repeat(random.nextInt(1, 5)) {
            val at = random.nextInt(t.length + 1)
            t = when (random.nextInt(4)) {
                0 -> t.substring(0, at) + pieces.random(random) + t.substring(at)
                1 -> t.removeRange(at, minOf(t.length, at + 1))
                2 -> t + t
                else -> t.substring(0, at) + pieces.random(random)
            }
        }
        return t.take(200)
    }
    private fun shown(t: String) = "Input: \"" + t.map { if (it.code in 32..126) it.toString() else "\\u%04x".format(it.code) }.joinToString("") + "\"  (seed $seed)"
    private fun inputs(times: Int = 20_000) = generateSequence { mutate(good.random(random)) }.take(times)

    @Test fun `known examples`() {
        assertEquals(listOf(1250L, 1250L, 700L, 125000L, 0L), listOf("12.50", "12,5", " 7 ", "1250", "0").map(Amounts::parse))
        for (bad in listOf("", ".", ".5", "5.", "1.234", "-1", "+1", "1.2.3", "1000000.01", "12 50", "\u0661")) assertNull(Amounts.parse(bad), shown(bad))
        assertEquals("12.05", Amounts.format(1205)); assertEquals("0.00", Amounts.format(0))
        assertEquals(listOf("a", "", "c"), Amounts.readLine("a,,c"))
        for (bad in listOf("\"a", "\"a\"b", "a\"b")) assertNull(Amounts.readLine(bad), shown(bad))
    }

    @Test fun `parse never throws and stays in its range`() = inputs().forEach { t ->
        val cents = runCatching { Amounts.parse(t) }.getOrElse { throw AssertionError("parse threw ${it::class.simpleName}. ${shown(t)}") }
        if (cents != null && cents !in 0..Amounts.MAX_CENTS) throw AssertionError("The result is $cents. ${shown(t)}")
    }

    @Test fun `what format writes, parse can read`() = repeat(20_000) {
        val cents = random.nextLong(Amounts.MAX_CENTS + 1)
        assertEquals(cents, Amounts.parse(Amounts.format(cents)), "$cents cents were written as ${Amounts.format(cents)} (seed $seed)")
    }

    @Test fun `what writeLine writes, readLine can read`() = repeat(20_000) {
        val fields = List(random.nextInt(1, 4)) { mutate(good.random(random)) }
        val line = Amounts.writeLine(fields)
        val back = runCatching { Amounts.readLine(line) }.getOrElse { throw AssertionError("readLine threw ${it::class.simpleName}. ${shown(line)}") }
        if (back != fields) throw AssertionError("Another result after writing and reading. ${shown(line)}")
    }

    @Test fun `readLine never throws`() = inputs().forEach { t -> runCatching { Amounts.readLine(t) }.onFailure { throw AssertionError("readLine threw ${it::class.simpleName}. ${shown(t)}") } }

    @Test fun `long input is fast and does not crash`() {
        for (text in listOf("1".repeat(9_999) + "x", "9".repeat(10_000), "\"".repeat(10_000), ",".repeat(10_000)))
            assertTimeoutPreemptively(Duration.ofSeconds(2), {
                for ((name, run) in listOf<Pair<String, () -> Unit>>("parse" to { Amounts.parse(text) }, "readLine" to { Amounts.readLine(text) }))
                    runCatching(run).onFailure { throw AssertionError("$name threw ${it::class.simpleName} for ${text.length} characters: ${text.take(12)}...${text.takeLast(2)}") }
            }, "More than 2 seconds for ${text.length} characters: ${text.take(12)}...${text.takeLast(2)}")
    }
}
