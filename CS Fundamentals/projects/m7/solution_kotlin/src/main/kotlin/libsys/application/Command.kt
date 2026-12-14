package libsys.application

import java.time.LocalDate
import java.util.Locale
import libsys.domain.Rejection

/** What one input line asks for, already checked for shape (fields, date) but not for business rules. */
sealed interface Command {
    val day: LocalDate

    data class Join(override val day: LocalDate, val memberId: String, val name: String, val plan: String) : Command
    data class Borrow(override val day: LocalDate, val memberId: String, val item: String, val title: String) : Command
    data class Return(override val day: LocalDate, val memberId: String, val item: String) : Command
    data class Lost(override val day: LocalDate, val memberId: String, val item: String) : Command
    data class Renew(override val day: LocalDate, val memberId: String, val item: String) : Command
    data class Pay(override val day: LocalDate, val memberId: String, val amount: String) : Command
    data class Waive(override val day: LocalDate, val memberId: String, val amount: String) : Command
    data class Upgrade(override val day: LocalDate, val memberId: String, val plan: String) : Command
    data class Leave(override val day: LocalDate, val memberId: String) : Command
    data class Statement(override val day: LocalDate, val memberId: String) : Command
    data class Bill(override val day: LocalDate) : Command
    data class Report(override val day: LocalDate, val kind: ReportKind) : Command

    enum class ReportKind { OVERDUE, BALANCES, ACTIVITY, PLANS }

    companion object {
        /** Rejects lines whose shape is wrong. Checks run in the legacy's order. */
        fun parse(f: List<String>, today: LocalDate): Command {
            if (f.size < 2) throw Rejection("missing fields")
            val day = runCatching { LocalDate.parse(f[0]) }.getOrElse { throw Rejection("bad date '${f[0]}'") }
            if (day.isAfter(today)) throw Rejection("future date $day")
            fun need(count: Int) = if (f.size < count) throw Rejection("missing fields") else f
            // The legacy upper-cased with the DEFAULT locale; Kotlin's uppercase() uses ROOT, so say it.
            return when (val name = f[1].uppercase(Locale.getDefault())) {
                "JOIN" -> need(5).let { Join(day, it[2], it[3], it[4]) }
                "BORROW" -> need(4).let { Borrow(day, it[2], it[3], it.getOrElse(4) { "?" }) }
                "RETURN" -> need(4).let { Return(day, it[2], it[3]) }
                "LOST" -> need(4).let { Lost(day, it[2], it[3]) }
                "RENEW" -> need(4).let { Renew(day, it[2], it[3]) }
                "PAY" -> need(4).let { Pay(day, it[2], it[3]) }
                "WAIVE" -> need(4).let { Waive(day, it[2], it[3]) }
                "UPGRADE" -> need(4).let { Upgrade(day, it[2], it[3]) }
                "LEAVE" -> Leave(day, need(3)[2])
                "STATEMENT" -> Statement(day, need(3)[2])
                "BILL" -> Bill(day)
                "REPORT" -> need(3)[2].let { kind ->
                    val k = ReportKind.entries.firstOrNull { it.name == kind.uppercase(Locale.getDefault()) }
                        ?: throw Rejection("unknown report '$kind'")
                    Report(day, k)
                }
                else -> throw Rejection("unknown command '$name'")
            }
        }
    }
}
