package senior

import org.jetbrains.lincheck.Lincheck
import org.jetbrains.lincheck.datastructures.Operation
import kotlin.test.Test

/** Lincheck runs small scenarios through many schedules and prints the one that fails. */
class TreiberStackTest {
    private val stack = TreiberStack<Int>()

    @Operation fun push(value: Int) = stack.push(value)
    @Operation fun pop(): Int? = stack.pop()

    @Test fun `behaves as if operations ran one at a time`() =
        Lincheck.runConcurrentTest(this::class)
}
