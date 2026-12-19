import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveTest {
    @Test fun `a declared name can be used, also in an inner block`() {
        assertEquals(emptyList<String>(), resolve(listOf(Decl("x", 1), Use("x", 2), Block(listOf(Use("x", 3))))))
    }

    @Test fun `an undeclared name, or a use before the declaration, is undefined`() {
        assertEquals(listOf("line 1: undefined 'y'", "line 2: undefined 'x'"),
            resolve(listOf(Use("y", 1), Use("x", 2), Decl("x", 3))))
    }

    @Test fun `declaring twice in one block is an error`() {
        assertEquals(listOf("line 2: 'x' already declared in this block"), resolve(listOf(Decl("x", 1), Decl("x", 2))))
    }

    @Test fun `an inner block may shadow an outer name`() {
        assertEquals(emptyList<String>(), resolve(listOf(Decl("x", 1), Block(listOf(Decl("x", 2), Use("x", 3))), Use("x", 4))))
    }

    @Test fun `a block's names are gone after the block ends`() {
        val program = listOf(Block(listOf(Decl("t", 1), Use("t", 2))), Use("t", 3), Decl("t", 4))
        assertEquals(listOf("line 3: undefined 't'"), resolve(program))
    }
}
