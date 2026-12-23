package drills

import kotlin.test.*

class Lesson42Test {
    @Test fun bearer_header() = assertEquals("Authorization: Bearer [redacted] 200", redact("Authorization: Bearer eyJh.b-c_d 200"))
    @Test fun lower_case_bearer() = assertFalse("secret" in redact("authorization: bearer secret"))
    @Test fun email() = assertEquals("login [email] ok", redact("login ana.silva+x@mail.example.com ok"))
    @Test fun json_values() = assertEquals(
        """{"user":"7","password":"[redacted]","refresh_token": "[redacted]"}""",
        redact("""{"user":"7","password":"hun\"ter2","refresh_token": "r1"}"""),
    )
    @Test fun query_values() = assertEquals("GET /x?token=[redacted]&page=2", redact("GET /x?token=abc&page=2"))
    @Test fun keeps_useful_text() {
        val line = "Sync finished: 12 notes, 3 tokens used, status=200"
        assertEquals(line, redact(line))
    }
}
