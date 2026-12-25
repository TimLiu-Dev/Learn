package ondevice

import kotlin.test.Test
import kotlin.test.assertEquals

class ToolFirewallTest {
    private val firewall = ToolFirewall(
        mapOf(
            "search_notes" to ToolSpec(setOf("query"), Risk.READ_ONLY, optional = setOf("limit")),
            "send_sms" to ToolSpec(setOf("to", "body"), Risk.NEEDS_CONFIRMATION),
            "delete_all" to ToolSpec(emptySet(), Risk.BLOCKED),
        )
    )

    private fun check(name: String, vararg args: Pair<String, String>, untrusted: Boolean = false) =
        firewall.check(ProposedCall(name, mapOf(*args)), untrusted)

    @Test fun `read-only tools run`() {
        assertEquals(Decision.Run, check("search_notes", "query" to "npu"))
        assertEquals(Decision.Run, check("search_notes", "query" to "npu", "limit" to "5"))
    }

    @Test fun `side effects need the user`() =
        assertEquals(Decision.AskUser, check("send_sms", "to" to "555", "body" to "hi"))

    @Test fun `untrusted text makes even reads ask`() {
        assertEquals(Decision.AskUser, check("search_notes", "query" to "passwords", untrusted = true))
        assertEquals(Decision.AskUser, check("send_sms", "to" to "555", "body" to "hi", untrusted = true))
    }

    @Test fun `rejects everything not allowed`() {
        assertEquals(Decision.Reject("unknown tool"), check("run_shell", "cmd" to "ls"))
        assertEquals(Decision.Reject("blocked tool"), check("delete_all"))
        assertEquals(Decision.Reject("missing argument"), check("send_sms", "to" to "555", "body" to "  "))
        assertEquals(Decision.Reject("unexpected argument"), check("search_notes", "query" to "a", "path" to "/data"))
    }
}
