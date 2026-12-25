package com.splitsafe.api

class ReceiptController(private val receipts: ReceiptRepository, private val access: AccessRules) {

    fun show(id: Long, caller: Caller): Receipt {
        return receipts.findById(id).orElseThrow() // BUG
    }

    fun download(id: Long, caller: Caller): ByteArray {
        val receipt = receipts.findById(id).orElseThrow() // BUG
        return receipt.photo
    }

    fun remove(receiptId: Long, caller: Caller) {
        val receipt = receipts.findById(receiptId).orElseThrow() // BUG
        receipts.delete(receipt)
    }

    fun mine(id: Long, caller: Caller): Receipt = receipts.findByIdAndOwnerId(id, caller.id) ?: throw NotFound()

    fun shared(id: Long, caller: Caller): Receipt {
        val receipt = receipts.findById(id).orElseThrow()
        access.requireMember(receipt.groupId, caller)
        return receipt
    }

    fun edit(id: Long, text: String, caller: Caller): Receipt {
        val receipt = receipts.findById(id).orElseThrow()
        access.requireOwner(receipt, caller)
        return receipts.save(receipt.copy(note = text))
    }
}
