import org.junit.Assert.assertEquals
import org.junit.Test

class AgentTest {
    private val weather: (Map<String, String>) -> String = { args ->
        val city = args["city"] ?: throw IllegalArgumentException("city is required")
        "12C in $city"
    }
    // A scripted model: calls a tool once, then answers with whatever the last tool said.
    private fun oneCall(name: String, args: Map<String, String>) = Model { history ->
        val last = history.last()
        if (last.role == "tool") Answer("Model saw: ${last.content}") else Calls(listOf(ToolCall("c1", name, args)))
    }

    @Test fun `a tool result goes back to the model`() {
        assertEquals("Model saw: 12C in Oslo",
            runAgent(oneCall("weather", mapOf("city" to "Oslo")), mapOf("weather" to weather), "Weather in Oslo?", 5))
    }

    @Test fun `an unknown tool becomes an error the model can read`() {
        assertEquals("Model saw: ERROR: unknown tool delete_all",
            runAgent(oneCall("delete_all", emptyMap()), mapOf("weather" to weather), "Clean up", 5))
    }

    @Test fun `bad arguments become an error, not a crash`() {
        assertEquals("Model saw: ERROR: city is required",
            runAgent(oneCall("weather", emptyMap()), mapOf("weather" to weather), "Weather?", 5))
    }

    @Test fun `the tool message carries the call id`() {
        var seen: Msg? = null
        val model = Model { h -> if (h.last().role == "tool") { seen = h.last(); Answer("ok") } else Calls(listOf(ToolCall("call_7", "weather", mapOf("city" to "Rome")))) }
        runAgent(model, mapOf("weather" to weather), "Rome?", 5)
        assertEquals(Msg("tool", "12C in Rome", "call_7"), seen)
    }

    @Test fun `a model that never stops is stopped`() {
        var runs = 0
        val counting: (Map<String, String>) -> String = { runs++; "pending" }
        val loop = Model { Calls(listOf(ToolCall("c", "poll", emptyMap()))) }
        assertEquals("STOPPED after 3 steps", runAgent(loop, mapOf("poll" to counting), "Is it done?", 3))
        assertEquals("the tool ran once per step", 3, runs)
    }
}
