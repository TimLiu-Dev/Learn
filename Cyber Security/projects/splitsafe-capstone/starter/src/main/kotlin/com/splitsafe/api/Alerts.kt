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
    fun alerts(caller: Caller): List<Alert> = refuse(HttpStatus.NOT_IMPLEMENTED, "Part C")
}
