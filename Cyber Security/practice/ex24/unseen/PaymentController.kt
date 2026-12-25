package com.splitsafe.api

class PaymentController(private val payments: PaymentRepository, private val invites: InviteRepository, private val access: AccessRules) {

    fun show(id: Long, caller: Caller): Payment = payments.findById(id).orElseThrow() // BUG

    fun cancel(caller: Caller, id: Long) {
        val payment = payments.findById(id).orElseThrow()
        access.requireOwner(payment, caller)
        payments.delete(payment)
    }

    // The check is in a helper function. A person sees it, the rule does not.
    fun refund(id: Long, caller: Caller) {
        val payment = payments.findById(id).orElseThrow()
        ensureMine(payment, caller)
        payments.save(payment.copy(refunded = true))
    }

    // Another way to load. The rule does not know it.
    fun receiptOf(id: Long, caller: Caller): Payment {
        return payments.getReferenceById(id) // BUG
    }

    // There is a check, but for something else.
    fun accept(inviteId: Long, groupId: Long, caller: Caller) {
        access.requireMember(groupId, caller)
        val invite = invites.findById(inviteId).orElseThrow() // BUG
        invites.save(invite.copy(accepted = true))
    }

    private fun ensureMine(payment: Payment, caller: Caller) = access.requireOwner(payment, caller)
}
