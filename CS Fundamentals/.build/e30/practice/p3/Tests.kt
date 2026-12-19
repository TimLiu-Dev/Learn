import org.junit.Assert.*
import org.junit.Test

class BorrowCheckTest {
    @Test fun `a move hands the value to a new owner`() {
        assertEquals("ok", check(listOf(Let("a"), Move("a", "b"), Use("b"))))
        assertEquals("moved.rs", "use of moved value: a", check(listOf(Let("a"), Move("a", "b"), Use("a"))))
    }

    @Test fun `many shared borrows at once are fine`() {
        val ops = listOf(Let("v"), Borrow("r1", "v"), Borrow("r2", "v"), Use("r1"), Use("r2"), Use("v"))
        assertEquals(ok, check(ops))
    }

    @Test fun `push while iterating is refused`() {
        val ops = listOf(Let("xs"), Borrow("it", "xs"), BorrowMut("p", "xs"), Use("p"))
        assertEquals("iterpush.rs", "cannot borrow xs as mutable because it is already borrowed", check(ops))
    }

    @Test fun `once the shared borrow ends, a mutable one is allowed`() {
        val ops = listOf(Let("xs"), Borrow("it", "xs"), Use("it"), EndBorrow("it"), BorrowMut("p", "xs"), Use("p"))
        assertEquals(ok, check(ops))
    }

    @Test fun `a mutable borrow excludes every other access`() {
        assertEquals("cannot borrow a as immutable because it is also borrowed as mutable",
            check(listOf(Let("a"), BorrowMut("m", "a"), Borrow("r", "a"))))
        assertEquals("cannot use a because it is mutably borrowed",
            check(listOf(Let("a"), BorrowMut("m", "a"), Use("a"))))
    }

    @Test fun `you can't move out from under a reference`() {
        assertEquals("cannot move out of a because it is borrowed",
            check(listOf(Let("a"), Borrow("r", "a"), Move("a", "b"), Use("r"))))
    }

    private val ok = "ok"
}
