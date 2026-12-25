package ondevice

import kotlinx.coroutines.test.runTest
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.exists
import kotlin.io.path.readLines
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelStoreTest {
    private val dir: Path = createTempDirectory("models")
    private fun file(name: String) = dir.resolve(name)
    private fun download(text: String) = file("download.part").also { it.writeText(text) }
    private suspend fun ModelStore.put(
        text: String,
        version: String,
        healthCheck: suspend (Path) -> Boolean = { true },
    ): Boolean {
        val file = download(text)
        return install(file, version, sha256(file), healthCheck)
    }

    @Test fun `hash matches a known value`() =
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", sha256(download("abc")))

    @Test fun `installs and survives a restart`() = runTest {
        assertNull(ModelStore(dir).active())
        assertTrue(ModelStore(dir).put("v1", "1"))
        assertEquals("v1", ModelStore(dir).active()?.readText()) // a new object, like a new process
    }

    @Test fun `keeps both files and a pointer`() = runTest {
        val store = ModelStore(dir)
        store.put("v1", "1")
        store.put("v2", "2")
        assertEquals("v1", file("model-1.litertlm").readText())
        assertEquals(listOf("model-2.litertlm", "model-1.litertlm"), file("current.txt").readLines())
    }

    @Test fun `a corrupt download changes nothing`() = runTest {
        val store = ModelStore(dir)
        store.put("v1", "1")
        val bad = download("half a file")
        assertFalse(store.install(bad, "2", "0".repeat(64)) { true })
        assertFalse(bad.exists())
        assertEquals("v1", store.active()?.readText())
    }

    @Test fun `the old model is active until the new one is healthy`() = runTest {
        val store = ModelStore(dir)
        store.put("v1", "1")
        val healthy = store.put("v2", "2") { new ->
            assertEquals("v2", new.readText())
            assertEquals("v1", store.active()?.readText())
            false
        }
        assertFalse(healthy)
        assertFalse(file("model-2.litertlm").exists())
        assertEquals("v1", store.active()?.readText())
        assertNull(store.recover()) // nothing crashed
    }

    @Test fun `an exception in the health check cleans up`() = runTest {
        val store = ModelStore(dir)
        store.put("v1", "1")
        assertFailsWith<IllegalStateException> { store.put("v2", "2") { error("cannot load") } }
        assertFalse(file("model-2.litertlm").exists())
        assertFalse(file("trying.txt").exists())
        assertEquals("v1", store.active()?.readText())
    }

    @Test fun `a crash in the health check does not repeat after the restart`() = runTest {
        ModelStore(dir).put("v1", "1")
        // This is what a native crash leaves behind: the new file and trying.txt.
        file("model-2.litertlm").writeText("v2")
        file("trying.txt").writeText("model-2.litertlm")
        val store = ModelStore(dir)
        assertEquals("model-2.litertlm", store.recover())
        assertFalse(file("model-2.litertlm").exists())
        assertEquals("v1", store.active()?.readText())
        assertNull(store.recover())
    }

    @Test fun `rollback returns to the previous version once`() = runTest {
        val store = ModelStore(dir)
        store.put("v1", "1")
        assertFalse(store.rollback())
        store.put("v2", "2")
        store.put("v2", "2") // the same version again must not hide version 1
        assertTrue(store.rollback())
        assertEquals("v1", store.active()?.readText())
        assertFalse(store.rollback())
    }
}
