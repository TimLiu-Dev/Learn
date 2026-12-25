package ex34

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Modifier

class RoadJudgeTest {
    private val ana = Caller(1)
    private val ben = Caller(2)
    private val groups = Groups { group, user -> group == 7L && user == ana.id }
    private val api = ReceiptApi(groups, Receipts(listOf(Receipt(7, "Bakery", 350), Receipt(7, "Museum", 2400), Receipt(8, "Hotel", 9000))))

    private fun membership(): Class<*> = try { Class.forName("ex34.Membership") } catch (_: ClassNotFoundException) { throw AssertionError("Create the class Membership in the package ex34") }

    @Test fun `Ana can use all three functions`() {
        assertEquals(2, api.list(7, ana).size)
        assertEquals("Bakery;350\nMuseum;2400", api.export(7, ana))
        assertEquals(2750, api.total(7, ana))
    }

    @Test fun `ATTACK Ben is a stranger everywhere`() {
        assertThrows(NotFound::class.java) { api.list(7, ben) }
        assertThrows(NotFound::class.java, { api.export(7, ben) }, "export gave Ben the receipts")
        assertThrows(NotFound::class.java, { api.total(7, ben) }, "total told Ben the sum")
    }

    @Test fun `ATTACK Ana cannot look into group 8`() {
        assertThrows(NotFound::class.java) { api.export(8, ana) }
    }

    @Test fun `receipts are only given out for a proof`() {
        val open = Receipts::class.java.methods.filter { it.declaringClass == Receipts::class.java && !it.isSynthetic }
        assertTrue(open.isNotEmpty() && open.all { membership() in it.parameterTypes }, "Every public function of Receipts needs a Membership. Found: " + open.joinToString { it.name + it.parameterTypes.map { p -> p.simpleName } })
    }

    @Test fun `nobody can create or change a proof without the check`() {
        val type = membership()
        assertTrue(type.declaredConstructors.filter { !it.isSynthetic }.all { Modifier.isPrivate(it.modifiers) }, "Make the constructor private")
        assertTrue(type.methods.none { it.name.startsWith("copy") || it.name.startsWith("set") }, "copy() or a var changes the group after the check. Use a normal class with val")
    }
}
