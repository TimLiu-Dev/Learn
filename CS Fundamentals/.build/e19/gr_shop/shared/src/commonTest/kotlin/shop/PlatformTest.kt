package shop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.uuid.Uuid

class PlatformTest {
    @Test fun orderIdsAreFreshUuids() {
        val id = newOrderId()
        println("running on $platformName: $id")
        assertEquals(36, id.length)
        assertNotEquals(id, newOrderId())
    }

    @Test fun theStandardLibraryAlreadyHasOne() {
        assertEquals(36, Uuid.random().toString().length)   // common code, no expect/actual needed
    }
}
