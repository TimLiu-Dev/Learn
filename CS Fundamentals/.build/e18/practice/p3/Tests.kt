import org.junit.Assert.assertEquals
import org.junit.Test

class AotVerdictTest {
    private val app = Jar("app.jar", 2444, 1000)
    private val lib = Jar("lib.jar", 90_000, 900)
    private val trained = Run("26.0.1", "macos", "aarch64", listOf(app, lib))

    @Test fun `the same setup uses the cache`() {
        assertEquals("use", verdict(trained, trained.copy()))
    }

    @Test fun `a JDK update invalidates the cache`() {
        assertEquals("reject: different JDK", verdict(trained, trained.copy(jdk = "26.0.2")))
    }

    @Test fun `a cache built on a Mac is useless on Linux x64`() {
        assertEquals("reject: different platform", verdict(trained, trained.copy(os = "linux", arch = "x64")))
    }

    @Test fun `extra jars may be appended but not prepended`() {
        val extra = Jar("metrics.jar", 5000, 1200)
        assertEquals("appended", "use", verdict(trained, trained.copy(classPath = listOf(app, lib, extra))))
        assertEquals("prepended", "reject: class path mismatch", verdict(trained, trained.copy(classPath = listOf(extra, app, lib))))
        assertEquals("dropped", "reject: class path mismatch", verdict(trained, trained.copy(classPath = listOf(app))))
    }

    @Test fun `a directory on the class path is refused`() {
        assertEquals("reject: directory on class path",
            verdict(trained, trained.copy(classPath = listOf(app, lib, Jar("build/classes", 0, 0)))))
    }

    @Test fun `a rebuilt jar is caught even at the same size`() {
        val rebuilt = app.copy(modified = 2000)
        assertEquals("reject: jar changed: app.jar", verdict(trained, trained.copy(classPath = listOf(rebuilt, lib))))
    }

    @Test fun `a different object header layout is refused`() {
        assertEquals("reject: flag mismatch", verdict(trained, trained.copy(compactHeaders = true)))
    }
}
