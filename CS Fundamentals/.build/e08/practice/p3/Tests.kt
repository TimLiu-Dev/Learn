import org.junit.Assert.*
import org.junit.Test

fun age(s: String): Res<String, Int> = s.toIntOrNull()?.let { Ok(it) } ?: Err("age '$s' is not a number")
fun adult(n: Int): Res<String, Int> = if (n >= 18) Ok(n) else Err("age $n is under 18")

class ResultTest {
    @Test fun `flatMap chains steps that succeed`() {
        assertEquals(Ok(30), age("30").flatMap { adult(it) })
    }

    @Test fun `flatMap passes on the step's own error`() {
        assertEquals(Err("age 12 is under 18"), age("12").flatMap { adult(it) })
    }

    @Test fun `flatMap stops at the first error`() {
        var ran = false
        val r = age("abc").flatMap { ran = true; adult(it) }
        assertEquals(Err("age 'abc' is not a number"), r)
        assertFalse("the second step must not run after an Err", ran)
    }

    @Test fun `both combines two successes`() {
        assertEquals(Ok("Ada is 36"), both(Ok("Ada"), age("36")) { n, a -> "$n is $a" })
    }

    @Test fun `both reports every error`() {
        val r = both(Err("name is blank"), age("x")) { n: String, a: Int -> "$n $a" }
        assertEquals(Err(listOf("name is blank", "age 'x' is not a number")), r)
    }

    @Test fun `both reports a single error too`() {
        assertEquals(Err(listOf("age 'x' is not a number")), both(Ok("Ada"), age("x")) { n, a -> "$n $a" })
    }
}
