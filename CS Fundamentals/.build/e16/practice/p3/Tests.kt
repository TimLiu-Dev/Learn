import org.junit.Assert.assertEquals
import org.junit.Test

class RecoverTest {
    private val disk = mapOf("inode" to "v1", "bitmap" to "v1", "superblock" to "ok")

    @Test fun `a committed transaction is replayed`() {
        val log = listOf(Begin(1), Write(1, "inode", "v2"), Write(1, "bitmap", "v2"), Commit(1))
        assertEquals(mapOf("inode" to "v2", "bitmap" to "v2", "superblock" to "ok"), recover(disk, log))
    }

    @Test fun `a transaction torn by the crash is ignored`() {
        val log = listOf(Begin(1), Write(1, "inode", "v2"))          // no Commit: never happened
        assertEquals(disk, recover(disk, log))
    }

    @Test fun `only committed transactions count`() {
        val log = listOf(Begin(1), Write(1, "inode", "v2"), Commit(1), Begin(2), Write(2, "bitmap", "v3"))
        assertEquals(mapOf("inode" to "v2", "bitmap" to "v1", "superblock" to "ok"), recover(disk, log))
    }

    @Test fun `a later transaction wins`() {
        val log = listOf(Begin(1), Write(1, "inode", "v2"), Commit(1), Begin(2), Write(2, "inode", "v3"), Commit(2))
        assertEquals("v3", recover(disk, log)["inode"])
    }

    @Test fun `recovering twice gives the same disk`() {
        val log = listOf(Begin(1), Write(1, "inode", "v2"), Commit(1), Begin(2), Write(2, "bitmap", "v3"))
        val once = recover(disk, log)
        assertEquals(once, recover(once, log))
    }

    @Test fun `the input map is not modified`() {
        val original = disk.toMap()
        recover(disk, listOf(Begin(1), Write(1, "inode", "v9"), Commit(1)))
        assertEquals(original, disk)
    }
}
