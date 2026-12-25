package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.web.bind.annotation.*

data class Payment(val to: Int, val cents: Long)

@RestController
class PaymentController(private val db: JdbcTemplate) {

    @PostMapping("/payments")
    fun pay(@RequestBody body: Payment, caller: Caller): Map<String, Long> {
        val balance = db.queryForObject("SELECT cents FROM users WHERE id = ?", Long::class.java, caller.id)!!
        if (body.cents > balance) refuse(HttpStatus.CONFLICT, "Not enough money")
        db.update("UPDATE users SET cents = cents - ? WHERE id = ?", body.cents, caller.id)
        db.update("UPDATE users SET cents = cents + ? WHERE id = ?", body.cents, body.to)
        db.update("INSERT INTO payments(sender_id, receiver_id, cents) VALUES (?, ?, ?)", caller.id, body.to, body.cents)
        return mapOf("balance" to balance - body.cents)
    }

    /** For the support team only. */
    @GetMapping("/support/payments")
    fun all(caller: Caller): List<Map<String, Any?>> {
        if (caller.role != "SUPPORT") refuse(HttpStatus.FORBIDDEN, "Only for support")
        return db.queryForList("SELECT id, sender_id, receiver_id, cents FROM payments")
    }
}
