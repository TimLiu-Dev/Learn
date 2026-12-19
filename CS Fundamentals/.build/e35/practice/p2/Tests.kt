import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TypeOfTest {
    private val inc = Lam("x", TInt, Add(Var("x"), Lit(1)))

    @Test fun `literals and a lambda`() {
        assertEquals(TInt, typeOf(Lit(3)))
        assertEquals(TBool, typeOf(BoolLit(true)))
        assertEquals(Fn(TInt, TInt), typeOf(inc))
    }

    @Test fun `applying a function gives its result type`() {
        assertEquals(TInt, typeOf(App(inc, Lit(41))))
        val apply = Lam("f", Fn(TInt, TInt), Lam("n", TInt, App(Var("f"), Var("n"))))
        assertEquals(Fn(Fn(TInt, TInt), Fn(TInt, TInt)), typeOf(apply))
    }

    @Test fun `wrong argument, or applying a non-function, is a TypeError`() {
        assertThrows("inc applied to true", TypeError::class.java) { typeOf(App(inc, BoolLit(true))) }
        assertThrows("3 applied to 4", TypeError::class.java) { typeOf(App(Lit(3), Lit(4))) }
    }

    @Test fun `if needs a Bool condition and branches of one type`() {
        assertEquals(TInt, typeOf(If(BoolLit(true), Lit(1), Lit(2))))
        assertThrows("if 1 then ...", TypeError::class.java) { typeOf(If(Lit(1), Lit(1), Lit(2))) }
        assertThrows("if true then 1 else false", TypeError::class.java) { typeOf(If(BoolLit(true), Lit(1), BoolLit(false))) }
    }

    @Test fun `variables come from the environment, and inner binders shadow outer ones`() {
        assertThrows("x is unbound", TypeError::class.java) { typeOf(Var("x")) }
        val shadow = Lam("x", TInt, Lam("x", TBool, Var("x")))
        assertEquals(Fn(TInt, Fn(TBool, TBool)), typeOf(shadow))
    }
}
