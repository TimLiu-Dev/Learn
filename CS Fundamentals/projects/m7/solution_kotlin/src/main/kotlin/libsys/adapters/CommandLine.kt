package libsys.adapters

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Driving adapter: parses `--today YYYY-MM-DD <events-file>` exactly as the legacy did.
 * A null today means "use the system clock" (the operators' shortcut); tests always pass it.
 */
data class CommandLine(val file: String, val today: LocalDate?) {

    /** Bad arguments, with the line to print. Exit code 2. */
    class Invalid(message: String) : Exception(message)

    companion object {
        const val USAGE = "usage: libbatch --today YYYY-MM-DD <events-file>"

        fun parse(args: Array<String>): CommandLine {
            var file: String? = null
            var todayText: String? = null
            var i = 0
            while (i < args.size) {
                when {
                    args[i] == "--today" -> todayText = args.getOrElse(++i) { "" }
                    args[i].startsWith("--") -> throw Invalid(USAGE)
                    else -> file = args[i]
                }
                i++
            }
            if (file == null) throw Invalid(USAGE)
            val today = todayText?.let {
                try {
                    LocalDate.parse(it)
                } catch (e: DateTimeParseException) {
                    throw Invalid("error: bad --today value '$it'")
                }
            }
            return CommandLine(file, today)
        }
    }
}
