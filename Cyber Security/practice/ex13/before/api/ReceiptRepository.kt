package com.splitsafe.api

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class ReceiptRepository(private val jdbc: JdbcTemplate) {
    private val sortColumns = mapOf("date" to "created_at", "shop" to "shop", "amount" to "cents")

    fun findByGroup(groupId: Long, sort: String): List<ReceiptView> {
        val column = sortColumns[sort] ?: "created_at"
        return jdbc.query("SELECT * FROM receipts WHERE group_id = ? ORDER BY $column", ReceiptView.mapper, groupId)
    }
}
