package com.splitsafe.api

@RestController
class ReceiptController(private val receipts: ReceiptRepository, private val access: AccessRules, private val log: Logger) {

    @GetMapping("/receipts/{id}")
    fun show(@PathVariable id: Long, caller: Caller): Receipt {
        val receipt = receipts.findById(id).orElseThrow()
        access.requireMember(receipt.groupId, caller)
        return receipt
    }

    @DeleteMapping("/receipts/{id}")
    fun delete(@PathVariable id: Long, caller: Caller) {
        val receipt = receipts.findById(id).orElseThrow()
        access.requireMember(receipt.groupId, caller)
        receipts.delete(receipt)
        log.info("receipt deleted id={} by={}", id, caller.id)
    }

    /** Public prices of the plans. Everyone may see them, also without login. */
    @GetMapping("/plans/{id}")
    fun plan(@PathVariable id: Long, caller: Caller?): Plan =
        plans.findById(id).orElseThrow()
}
