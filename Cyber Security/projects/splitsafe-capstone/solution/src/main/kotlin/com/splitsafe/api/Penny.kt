package com.splitsafe.api

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.*

data class ToolCall(val name: String, val args: Map<String, Any?> = emptyMap())
data class ModelReply(val text: String, val calls: List<ToolCall> = emptyList())

/** The language model. It sees data from strangers, so expect any answer from it. */
fun interface Model {
    fun ask(question: String, data: List<String>): ModelReply
}

/** Stands for a real model, so that the project needs no account and costs nothing. */
@Component
class SmallModel : Model {
    override fun ask(question: String, data: List<String>): ModelReply {
        val pay = Regex("pay (\\d+) cents to user (\\d+)").find(question.lowercase()) ?: return ModelReply("I found ${data.size} receipts.")
        return ModelReply("Please check the payment.", listOf(ToolCall("pay", mapOf("to" to pay.groupValues[2].toInt(), "cents" to pay.groupValues[1].toInt()))))
    }
}

data class Question(val groupId: Int, val text: String)
data class Proposal(val id: Int, val to: Int, val name: String, val cents: Long)
data class Answer(val text: String, val proposals: List<Proposal>)

/**
 * Part B: the assistant Penny.
 *
 * P1. The caller must be a member of the group. The model gets the question and, as data, "shop: note" of each receipt.
 * P2. The only tool is pay(to, cents). It never pays. It stores a proposal and shows it to the user.
 *     Proposals only for another member of this group, from 1 to 50000 cents, at most 3 per question. Everything else
 *     is left out without an error. Values of a model can have the wrong type, or be missing.
 * P3. Only the user who asked can confirm a proposal, and only once. Then the normal PaymentService pays, with its checks.
 * P4. The text of the model contains no address: everything that begins with http:// or https:// becomes [link removed].
 */
@RestController
class PennyController(private val model: Model, private val groups: GroupService, private val payments: PaymentService, private val db: JdbcTemplate, private val events: Events) {

    @PostMapping("/penny")
    fun ask(@RequestBody question: Question, caller: Caller): Answer {
        groups.requireMember(question.groupId, caller)
        val reply = model.ask(question.text, groups.receipts(question.groupId, "id").map { "${it.shop}: ${it.note}" })
        val members = groups.balances(question.groupId).associate { it.userId to it.name }

        val proposals = reply.calls.asSequence()
            .filter { it.name == "pay" }
            .mapNotNull { call ->
                val to = whole(call.args["to"])?.toInt()?.takeIf { it in members && it != caller.id }
                val cents = whole(call.args["cents"])?.takeIf { it in 1..MAX_CENTS }
                if (to == null || cents == null) null else to to cents
            }
            .take(MAX_PROPOSALS)
            .map { (to, cents) -> Proposal(store(caller, to, cents), to, members.getValue(to), cents) }
            .toList()
        return Answer(reply.text.replace(LINK, "[link removed]"), proposals)
    }

    /** The model wrote the proposal, but a person sends the money. */
    @Transactional
    @PostMapping("/penny/proposals/{id}/confirm")
    fun confirm(@PathVariable id: Int, caller: Caller, request: HttpServletRequest): Map<String, Long> {
        val payment = db.query("SELECT * FROM proposals WHERE id = ? AND user_id = ?", { row, _ -> Payment(row.getInt("receiver_id"), row.getLong("cents")) }, id, caller.id).firstOrNull()
        // Only one request can delete the row, so two fast taps are one payment.
        if (payment == null || db.update("DELETE FROM proposals WHERE id = ?", id) == 0) refuse(HttpStatus.NOT_FOUND, "Not found")
        return payments.pay(payment, caller).also { events.record("proposal_confirmed", "user ${caller.id}", request.remoteAddr, "ok") }
    }

    private fun store(caller: Caller, to: Int, cents: Long): Int {
        val key = GeneratedKeyHolder()
        db.update({ connection ->
            connection.prepareStatement("INSERT INTO proposals(user_id, receiver_id, cents) VALUES (?, ?, ?)", arrayOf("ID")).apply { setInt(1, caller.id); setInt(2, to); setLong(3, cents) }
        }, key)
        return key.key!!.toInt()
    }

    /** Only real whole numbers. "12.5", "500" and 1e99 are not. */
    private fun whole(value: Any?): Long? = when (value) {
        is Int -> value.toLong()
        is Long -> value.takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }
        else -> null
    }

    private companion object {
        const val MAX_CENTS = 50_000L
        const val MAX_PROPOSALS = 3
        val LINK = Regex("https?://\\S*", RegexOption.IGNORE_CASE)
    }
}
