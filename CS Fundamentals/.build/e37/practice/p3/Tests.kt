import org.junit.Assert.*
import org.junit.Test

class ParseTest {
    private fun error(line: String): String =
        try { parse(line); "no error for <$line>" } catch (e: IllegalArgumentException) { e.message ?: "" }

    @Test fun `a pipeline with redirections`() {
        assertEquals(
            listOf(Command(listOf("sort", "-rn"), input = "nums.txt"), Command(listOf("head", "-2"), output = "top.txt")),
            parse("sort -rn < nums.txt | head -2 > top.txt"))
    }

    @Test fun `operators need no spaces around them`() {
        assertEquals(listOf("sort", "<", "in.txt", "|", "uniq", "-c", ">", "out.txt"), tokenize("sort<in.txt|uniq -c>out.txt"))
        assertEquals(listOf(Command(listOf("sort"), input = "in.txt"), Command(listOf("uniq", "-c"), output = "out.txt")),
            parse("sort<in.txt|uniq -c>out.txt"))
    }

    @Test fun `quotes keep spaces and operators inside one word`() {
        assertEquals(listOf("grep", "a | b", "log.txt"), tokenize("grep 'a | b' log.txt"))
    }

    @Test fun `an empty line has no stages`() {
        assertEquals(emptyList<Command>(), parse("   "))
    }

    @Test fun `empty stages are syntax errors`() {
        assertEquals("syntax error", error("ls |"))
        assertEquals("syntax error", error("| wc -l"))
        assertEquals("syntax error", error("ls || wc"))
    }

    @Test fun `a redirection needs a file name`() {
        assertEquals("syntax error", error("sort <"))
        assertEquals("syntax error", error("sort > | wc"))
    }
}
