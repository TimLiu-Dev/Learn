package drills

private const val SECRET_NAMES = "access_token|refresh_token|token|password"
private val bearer = Regex("""\b(Bearer)\s+\S+""", RegexOption.IGNORE_CASE)
private val email = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")
private val jsonSecret = Regex("""("(?:$SECRET_NAMES)"\s*:\s*")(?:\\.|[^"\\])*""")
private val querySecret = Regex("""(\b(?:$SECRET_NAMES)=)[^&\s"]+""")

fun redact(line: String): String = line
    .replace(bearer) { "${it.groupValues[1]} [redacted]" }
    .replace(jsonSecret) { "${it.groupValues[1]}[redacted]" }
    .replace(querySecret) { "${it.groupValues[1]}[redacted]" }
    .replace(email, "[email]")
