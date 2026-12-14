import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TraceParentTest {
    val t = "0af7651916cd43dd8448eb211c80319c"
    val p = "b7ad6b7169203331"

    @Test fun `the spec's example parses`() {
        assertEquals(TraceParent(t, p, true), parse("00-$t-$p-01"))
        assertEquals("not sampled", TraceParent(t, p, false), parse("00-$t-$p-00"))
    }

    @Test fun `sampled is the lowest bit of the flags`() {
        assertEquals("flags 03 has bit 0 set", true, parse("00-$t-$p-03")?.sampled)
        assertEquals("flags 02 doesn't", false, parse("00-$t-$p-02")?.sampled)
    }

    @Test fun `malformed headers are rejected`() {
        assertNull("uppercase hex", parse("00-${t.uppercase()}-$p-01"))
        assertNull("all-zero trace id", parse("00-${"0".repeat(32)}-$p-01"))
        assertNull("all-zero parent id", parse("00-$t-${"0".repeat(16)}-01"))
        assertNull("too short", parse("00-$t-${p.drop(1)}-01"))
        assertNull("not hex", parse("00-$t-${p.dropLast(1)}g-01"))
        assertNull("missing", parse(null))
    }

    @Test fun `version rules`() {
        assertNull("ff is invalid", parse("ff-$t-$p-01"))
        assertNull("00 can't have extra fields", parse("00-$t-$p-01-extra"))
        assertEquals("a future version is read with the 00 layout", TraceParent(t, p, true), parse("cc-$t-$p-01-what-comes-next"))
        assertNull("but only if a dash follows", parse("cc-$t-$p-01x"))
    }

    @Test fun `the child keeps the trace and the sampling decision`() {
        assertEquals("00-$t-00f067aa0ba902b7-01", child(TraceParent(t, p, true), "00f067aa0ba902b7"))
        assertEquals("00-$t-00f067aa0ba902b7-00", child(TraceParent(t, p, false), "00f067aa0ba902b7"))
    }
}
