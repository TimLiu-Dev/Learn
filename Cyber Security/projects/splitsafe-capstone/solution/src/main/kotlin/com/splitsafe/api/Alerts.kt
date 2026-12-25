package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.*

/** The security log. Never write a password or a token into it. The login writes here already. */
@Component
class Events(private val db: JdbcTemplate) {
    fun record(type: String, account: String, ip: String, result: String) {
        db.update("INSERT INTO events(at, type, account, ip, result) VALUES (?, ?, ?, ?, ?)", System.currentTimeMillis(), type, account, ip, result)
    }
}

data class Alert(val ip: String, val since: Long, val accounts: Int, val broken: List<String>)

/**
 * Part C: one alert that people trust.
 *
 * A1. GET /support/alerts is only for the role SUPPORT. Others get 403.
 * A2. One alert for each address with wrong passwords for at least 10 different accounts within 5 minutes.
 *     since: the time of the first failure in the first such window. accounts: different accounts with failures from there.
 *     broken: sorted accounts with a successful login from this address at or after since.
 * A3. Creating and withdrawing a link, and confirming a proposal, also write an event: "link_created", "link_withdrawn",
 *     "proposal_confirmed". account is "user " and the id, result is "ok".
 */
@RestController
class AlertController(private val db: JdbcTemplate) {

    @GetMapping("/support/alerts")
    fun alerts(caller: Caller): List<Alert> {
        if (caller.role != "SUPPORT") refuse(HttpStatus.FORBIDDEN, "Only for support")
        val logins = db.query("SELECT * FROM events WHERE type = 'login' ORDER BY at, id", { row, _ -> Login(row.getLong("at"), row.getString("account"), row.getString("ip"), row.getString("result") == "ok") })
        return logins.groupBy { it.ip }.mapNotNull { (ip, own) -> alert(ip, own) }
    }

    private fun alert(ip: String, logins: List<Login>): Alert? {
        val failures = logins.filter { !it.ok }
        val since = failures.firstOrNull { first ->
            failures.filter { it.at >= first.at && it.at < first.at + WINDOW }.distinctBy { it.account }.size >= ACCOUNTS
        }?.at ?: return null
        return Alert(ip, since, failures.distinctBy { it.account }.size, logins.filter { it.ok && it.at >= since }.map { it.account }.distinct().sorted())
    }

    private data class Login(val at: Long, val account: String, val ip: String, val ok: Boolean)

    private companion object { const val WINDOW = 5 * 60_000L; const val ACCOUNTS = 10 }
}
