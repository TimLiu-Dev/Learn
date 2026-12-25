package ex08

import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable

/** Runs the whole table: every caller tries every function. */
class GroupJudgeTest {
    private val callers = linkedMapOf(
        "owner" to Caller(1, Role.MEMBER, "birch"),
        "member" to Caller(2, Role.MEMBER, "birch"),
        "colleague" to Caller(3, Role.MEMBER, "birch"),
        "admin" to Caller(4, Role.ADMIN, "birch"),
        "support" to Caller(5, Role.SUPPORT, "birch"),
        "foreign admin" to Caller(9, Role.ADMIN, "maple"),
        "foreign member" to Caller(8, Role.MEMBER, "maple"),
    )

    private fun service() = GroupService(
        groups = listOf(
            Group(7, "birch", "Berlin trip", owner = 1, members = setOf(1, 2)),
            Group(8, "maple", "Berlin office", owner = 8, members = setOf(8)),
        ),
        receipts = listOf(
            Receipt(1001, 7, author = 2, shop = "Bakery", cents = 1250),
            Receipt(1002, 7, author = 2, shop = "Hotel", cents = 30000, approvedBy = 4),
            Receipt(1003, 7, author = 4, shop = "Taxi", cents = 2000),
            Receipt(2001, 8, author = 8, shop = "Lawyer", cents = 99900),
        ),
    )

    private fun outcome(call: () -> Any?): String = try { call(); "ok" } catch (e: NotFound) { "404" } catch (e: Forbidden) { "403" }

    /** Expected results in the order of [callers]. */
    private fun table(vararg expected: String, call: GroupService.(Caller) -> Any?) = assertAll(
        callers.entries.zip(expected.toList()).map { (caller, want) ->
            Executable { assertEquals(want, outcome { service().call(caller.value) }, caller.key) }
        },
    )

    //                                              owner  member colleague admin support foreign admin, member
    @Test fun `read a group`() = table("ok", "ok", "404", "ok", "ok", "404", "404") { readGroup(it, 7) }
    @Test fun `rename a group`() = table("ok", "403", "404", "ok", "403", "404", "404") { renameGroup(it, 7, "New") }
    @Test fun `delete a group`() = table("ok", "403", "404", "ok", "403", "404", "404") { deleteGroup(it, 7) }
    @Test fun `read a receipt`() = table("ok", "ok", "404", "ok", "ok", "404", "404") { readReceipt(it, 1001) }
    @Test fun `edit a receipt - only its author`() = table("403", "ok", "404", "403", "403", "404", "404") { editReceipt(it, 1001, mapOf("shop" to "Cafe")) }
    @Test fun `approve a receipt`() = table("403", "403", "404", "ok", "403", "404", "404") { approveReceipt(it, 1001) }
    @Test fun `export - only the admin`() = table("403", "403", "403", "ok", "403", "ok", "403") { export(it) }

    @Test
    fun `search shows only groups that the caller may read`() {
        fun found(who: String) = service().search(callers.getValue(who), "berlin").map { it.id }
        assertEquals(listOf(7), found("member"))
        assertEquals(emptyList<Int>(), found("colleague"), "The names of foreign groups are a leak too")
        assertEquals(listOf(7), found("admin"))
        assertEquals(listOf(8), found("foreign admin"))
    }

    @Test
    fun `attack - write fields that belong to others`() {
        val service = service()
        val ben = callers.getValue("member")
        val edited = service.editReceipt(ben, 1001, mapOf("cents" to 1300, "approvedBy" to 2, "groupId" to 8, "author" to 1))
        assertEquals(1300, edited.cents)
        assertNull(edited.approvedBy, "Ben approved his own receipt")
        assertEquals(7, edited.groupId, "Ben moved a receipt into a group of another company")
    }

    @Test
    fun `attack - change a receipt after its approval`() {
        assertThrows(Forbidden::class.java) { service().editReceipt(callers.getValue("member"), 1002, mapOf("cents" to 900000)) }
    }

    @Test
    fun `attack - approve your own receipt`() {
        assertThrows(Forbidden::class.java) { service().approveReceipt(callers.getValue("admin"), 1003) }
    }

    @Test
    fun `attack - the export of the previous caller`() {
        val service = service()
        assertEquals(setOf(1001, 1002, 1003), service.export(callers.getValue("admin")).map { it.id }.toSet())
        assertEquals(listOf(2001), service.export(callers.getValue("foreign admin")).map { it.id }, "maple received the data of birch")
    }

    @Test
    fun `a refused delete changes nothing`() {
        val service = service()
        outcome { service.deleteGroup(callers.getValue("foreign admin"), 7) }
        assertEquals("ok", outcome { service.readGroup(callers.getValue("owner"), 7) }, "The group is gone, although the caller got an error")
    }
}
