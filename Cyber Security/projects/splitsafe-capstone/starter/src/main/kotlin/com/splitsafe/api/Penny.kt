package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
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
class PennyController(private val model: Model) {

    @PostMapping("/penny")
    fun ask(@RequestBody question: Question, caller: Caller): Answer = refuse(HttpStatus.NOT_IMPLEMENTED, "Part B")

    /** Answer: the same as POST /payments. Unknown, foreign and used proposals: 404 */
    @PostMapping("/penny/proposals/{id}/confirm")
    fun confirm(@PathVariable id: Int, caller: Caller): Map<String, Long> = refuse(HttpStatus.NOT_IMPLEMENTED, "Part B")
}
