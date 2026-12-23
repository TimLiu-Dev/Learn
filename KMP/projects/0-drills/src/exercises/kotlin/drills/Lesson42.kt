package drills

/**
 * Clean a log line before it leaves the device.
 *  - "Bearer <anything up to whitespace>"        -> "Bearer [redacted]"  (ignore upper/lower case)
 *  - email addresses                             -> "[email]"
 *  - JSON or query values for token, access_token, refresh_token, password
 *        "password":"hunter2"  -> "password":"[redacted]"
 *        ?token=abc&x=1        -> ?token=[redacted]&x=1
 *  Leave everything else readable, or the log is useless.
 */
fun redact(line: String): String = TODO("Lesson 42")
