import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MaxStackTest {
    private fun push(n: String) = Op(n, 0, 1)
    private val ireturn = Op("ireturn", 1, 0, falls = false)

    @Test fun `straight-line arithmetic`() {
        // (7 - 2) * 3: bipush 7, iconst_2, isub, iconst_3, imul, ireturn
        val code = listOf(push("bipush 7"), push("iconst_2"), Op("isub", 2, 1), push("iconst_3"), Op("imul", 2, 1), ireturn)
        assertEquals(2, maxStack(code))
    }

    @Test fun `the compare idiom, where both paths reach the join with one value`() {
        val code = listOf(
            push("iload_0"), push("iload_1"), Op("if_icmplt", 2, 0, jump = 5),   // 0..2
            push("iconst_0"), Op("goto", 0, 0, jump = 6, falls = false),          // 3..4
            push("iconst_1"),                                                     // 5
            ireturn,                                                              // 6
        )
        assertEquals(2, maxStack(code))
    }

    @Test fun `popping an empty stack is an error`() {
        assertThrows(IllegalStateException::class.java) { maxStack(listOf(push("iconst_1"), Op("iadd", 2, 1), ireturn)) }
    }

    @Test fun `two paths with different heights are an error`() {
        // the branch reaches index 4 with an empty stack, the fall-through with two values: the verifier would reject this
        val code = listOf(push("iload_0"), Op("ifeq", 1, 0, jump = 4), push("iconst_1"), push("iconst_2"), push("iconst_3"), ireturn)
        assertThrows(IllegalStateException::class.java) { maxStack(code) }
    }

    @Test fun `unreachable code is ignored`() {
        val code = listOf(push("iconst_1"), ireturn, push("dead 1"), push("dead 2"), push("dead 3"), Op("pop3", 3, 0))
        assertEquals(1, maxStack(code))
    }
}
