import org.junit.Assert.assertEquals
import org.junit.Test

class LayersTest {
    private val base = listOf("bin/hello" to "echo hello", "etc/motd" to "v1", "etc/old.conf" to "legacy")

    @Test fun `one layer is just its files`() {
        assertEquals(mapOf("bin/hello" to "echo hello", "etc/motd" to "v1", "etc/old.conf" to "legacy"), applyLayers(listOf(base)))
    }

    @Test fun `a later layer replaces a file`() {
        assertEquals("v2", applyLayers(listOf(base, listOf("etc/motd" to "v2")))["etc/motd"])
    }

    @Test fun `a whiteout deletes a file from a lower layer`() {
        val fs = applyLayers(listOf(base, listOf("etc/.wh.old.conf" to "")))
        assertEquals(listOf("bin/hello", "etc/motd"), fs.keys.toList())
    }

    @Test fun `a whiteout of a directory deletes everything under it, and only that`() {
        val lower = listOf("etc/conf.d/a" to "1", "etc/conf.d/b/c" to "2", "etc/conf.dx" to "keep")
        val fs = applyLayers(listOf(lower, listOf("etc/.wh.conf.d" to "")))
        assertEquals(mapOf("etc/conf.dx" to "keep"), fs)
    }

    @Test fun `a file can come back in a later layer`() {
        val fs = applyLayers(listOf(base, listOf("etc/.wh.motd" to ""), listOf("etc/motd" to "v3")))
        assertEquals("v3", fs["etc/motd"])
    }

    @Test fun `a whiteout at the top level and of a missing file are fine`() {
        val fs = applyLayers(listOf(listOf("top" to "x", "bin/hello" to "hi"), listOf(".wh.top" to "", "bin/.wh.nothing" to "")))
        assertEquals(mapOf("bin/hello" to "hi"), fs)
    }
}
