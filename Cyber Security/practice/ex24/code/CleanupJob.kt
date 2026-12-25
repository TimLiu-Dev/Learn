package com.splitsafe.api

/** Runs at night. There is no user, so there is nobody to check. */
class CleanupJob(private val receipts: ReceiptRepository) {
    fun removeOld(ids: List<Long>) {
        for (id in ids) {
            val receipt = receipts.findById(id).orElseThrow()
            if (receipt.isExpired()) receipts.delete(receipt)
        }
    }
}
