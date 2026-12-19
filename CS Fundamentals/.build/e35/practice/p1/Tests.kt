import org.junit.Assert.assertEquals
import org.junit.Test

class SubstTest {
    private val x = V("x"); private val y = V("y"); private val z = V("z")

    @Test fun `a matching variable is replaced, others are not`() {
        assertEquals(y, subst(x, "x", y))
        assertEquals(z, subst(z, "x", y))
        assertEquals(App(y, z), subst(App(x, z), "x", y))
    }

    @Test fun `a lambda that binds x again is left alone`() {
        val t = Lam("x", App(x, x))
        assertEquals(t, subst(t, "x", y))
    }

    @Test fun `substitution goes under a lambda when nothing is captured`() {
        assertEquals(Lam("y", App(z, y)), subst(Lam("y", App(x, y)), "x", z))
    }

    @Test fun `a binder that would capture a free variable is renamed`() {
        // (\y. x)[x := y] must be a function that ignores its argument and returns the outer y
        assertEquals(Lam("y'", y), subst(Lam("y", x), "x", y))
    }

    @Test fun `the fresh name avoids names already used in the body`() {
        // (\y. x y')[x := y]: y' is taken, so the parameter becomes y''
        val t = Lam("y", App(x, V("y'")))
        assertEquals(Lam("y''", App(y, V("y'"))), subst(t, "x", y))
    }
}
