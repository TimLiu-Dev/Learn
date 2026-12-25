package com.splitsafe.api

import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository

@Repository
class ReceiptRepository(private val jdbc: JdbcTemplate) {

    /** Any column can be used for sorting, for example "shop" or "cents DESC". */
    fun findByGroup(groupId: Long, sort: String): List<ReceiptView> {
        val column = if (sort == "date") "created_at" else sort
        return jdbc.query("SELECT * FROM receipts WHERE group_id = ? ORDER BY $column", ReceiptView.mapper, groupId)
    }

    fun countByGroups(groupIds: List<Long>): Int {
        val marks = groupIds.joinToString(",") { "?" }
        return jdbc.queryForObject("SELECT count(*) FROM receipts WHERE group_id IN ($marks)", Int::class.java, *groupIds.toTypedArray())
    }
}
