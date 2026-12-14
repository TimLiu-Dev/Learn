import org.junit.Assert.assertEquals
import org.junit.Test

class SourceSetTest {
    private val targets = mapOf("jvm" to "jvmMain", "wasmJs" to "wasmJsMain", "iosArm64" to "iosArm64Main")

    @Test fun `a leaf sees itself and every ancestor`() {
        assertEquals(listOf("iosArm64Main", "iosMain", "appleMain", "nativeMain", "commonMain"), sourceSetsFor("iosArm64Main"))
        assertEquals(listOf("jvmMain", "commonMain"), sourceSetsFor("jvmMain"))
    }

    @Test fun `commonMain is its own whole chain`() {
        assertEquals(listOf("commonMain"), sourceSetsFor("commonMain"))
    }

    @Test fun `one actual per target is enough`() {
        val actuals = mapOf(
            "jvmMain" to setOf("newOrderId"),
            "wasmJsMain" to setOf("newOrderId"),
            "iosArm64Main" to setOf("newOrderId"),
        )
        assertEquals(emptyList<String>(), missingActuals(targets, setOf("newOrderId"), actuals))
    }

    @Test fun `an actual in an intermediate source set covers every target below it`() {
        val actuals = mapOf(
            "jvmMain" to setOf("newOrderId"),
            "webMain" to setOf("newOrderId"),          // covers wasmJs (and js)
            "appleMain" to setOf("newOrderId"),        // covers every Apple target
        )
        assertEquals(emptyList<String>(), missingActuals(targets, setOf("newOrderId"), actuals))
    }

    @Test fun `missing actuals are reported per target, names sorted`() {
        val actuals = mapOf(
            "jvmMain" to setOf("newOrderId", "platformName"),
            "wasmJsMain" to setOf("platformName"),
        )
        assertEquals(
            listOf("wasmJs: newOrderId", "iosArm64: newOrderId", "iosArm64: platformName"),
            missingActuals(targets, setOf("platformName", "newOrderId"), actuals),
        )
    }
}
