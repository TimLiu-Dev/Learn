package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

data class Payment(val to: Int, val cents: Long)

@Service
class PaymentService(private val db: JdbcTemplate) {

    @Transactional
    fun pay(body: Payment, caller: Caller): Map<String, Long> {
        if (body.cents <= 0 || body.to == caller.id) refuse(HttpStatus.BAD_REQUEST, "Not a valid payment")
        // Check and change are one step, so parallel requests cannot spend the same money.
        if (db.update("UPDATE users SET cents = cents - ? WHERE id = ? AND cents >= ?", body.cents, caller.id, body.cents) == 0) refuse(HttpStatus.CONFLICT, "Not enough money")
        if (db.update("UPDATE users SET cents = cents + ? WHERE id = ?", body.cents, body.to) == 0) refuse(HttpStatus.BAD_REQUEST, "Not a valid payment")
        db.update("INSERT INTO payments(sender_id, receiver_id, cents) VALUES (?, ?, ?)", caller.id, body.to, body.cents)
        return mapOf("balance" to db.queryForObject("SELECT cents FROM users WHERE id = ?", Long::class.java, caller.id)!!)
    }

}

@RestController
class PaymentController(private val db: JdbcTemplate, private val payments: PaymentService) {

    @PostMapping("/payments")
    fun pay(@RequestBody body: Payment, caller: Caller): Map<String, Long> = payments.pay(body, caller)

    /** For the support team only. */
    @GetMapping("/support/payments")
    fun all(caller: Caller): List<Map<String, Any?>> {
        if (caller.role != "SUPPORT") refuse(HttpStatus.FORBIDDEN, "Only for support")
        return db.queryForList("SELECT id, sender_id, receiver_id, cents FROM payments")
    }
}
