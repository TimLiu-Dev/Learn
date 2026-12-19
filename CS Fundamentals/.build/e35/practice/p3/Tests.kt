import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UnifyTest {
    private val t0 = TVar(0); private val t1 = TVar(1); private val t2 = TVar(2)

    @Test fun `a variable unifies with a constant`() {
        val u = Unifier()
        u.unify(t0, INT)
        assertEquals(INT, u.resolve(t0))
    }

    @Test fun `function types unify part by part, in either order`() {
        val u = Unifier()
        u.unify(TFun(t0, INT), TFun(BOOL, t1))
        assertEquals(TFun(BOOL, INT), u.resolve(TFun(t0, t1)))
    }

    @Test fun `solutions chain through other variables`() {
        val u = Unifier()
        u.unify(t0, t1)
        u.unify(t1, TFun(t2, t2))
        u.unify(t2, INT)
        assertEquals(TFun(INT, INT), u.resolve(t0))
    }

    @Test fun `different constants, or a constant and a function, do not unify`() {
        assertThrows("int with bool", TypeError::class.java) { Unifier().unify(INT, BOOL) }
        assertThrows("int with t0 -> t0", TypeError::class.java) { Unifier().unify(INT, TFun(t0, t0)) }
        val u = Unifier()
        u.unify(t0, INT)
        assertThrows("t0 is already int", TypeError::class.java) { u.unify(t0, BOOL) }
    }

    @Test fun `the occurs check rejects an infinite type`() {
        // \x. x x needs t0 = t0 -> t1
        assertThrows("t0 = t0 -> t1", TypeError::class.java) { Unifier().unify(t0, TFun(t0, t1)) }
        val u = Unifier()
        u.unify(t1, TFun(t0, INT))
        assertThrows("t0 = t1, where t1 = t0 -> int", TypeError::class.java) { u.unify(t0, t1) }
    }

    @Test fun `a variable unified with itself is fine`() {
        val u = Unifier()
        u.unify(TFun(t0, t0), TFun(t0, t0))
        assertEquals(TFun(t0, t0), u.resolve(TFun(t0, t0)))
    }
}
