package ondevice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class RetrievalTest {
    @Test fun `scales to unit length and int8`() {
        assertContentEquals(byteArrayOf(76, 102), toInt8Unit(floatArrayOf(3f, 4f)))
        assertContentEquals(byteArrayOf(-127, 0), toInt8Unit(floatArrayOf(-9f, 0f)))
        assertContentEquals(byteArrayOf(0, 0), toInt8Unit(floatArrayOf(0f, 0f)))
    }

    @Test fun `finds the nearest vectors`() {
        val index = mapOf(
            "heart" to toInt8Unit(floatArrayOf(1f, 0.1f)),
            "lung" to toInt8Unit(floatArrayOf(0.7f, 0.7f)),
            "car" to toInt8Unit(floatArrayOf(-1f, 0f)),
        )
        assertEquals(listOf("heart", "lung"), topK(toInt8Unit(floatArrayOf(1f, 0f)), index, 2))
    }

    @Test fun `does not overflow on long vectors`() {
        val same = ByteArray(768) { 100 }
        assertEquals(listOf("same"), topK(same, mapOf("opposite" to ByteArray(768) { -100 }, "same" to same), 1))
    }

    @Test fun `fusion rewards ids found by both searches`() {
        assertEquals(
            listOf("d2", "d1", "d4", "d3"),
            fuseRankings(listOf(listOf("d1", "d2", "d3"), listOf("d2", "d4", "d1"))),
        )
        assertEquals(listOf("a", "b"), fuseRankings(listOf(listOf("b"), listOf("a"))))
    }
}
