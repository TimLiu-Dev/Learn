package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.*
import java.sql.ResultSet

data class Receipt(val id: Int, val groupId: Int, val authorId: Int, val shop: String, val note: String, val cents: Long, val approved: Boolean)

@Service
class GroupService(private val db: JdbcTemplate) {
    private fun read(row: ResultSet) = Receipt(row.getInt("id"), row.getInt("group_id"), row.getInt("author_id"), row.getString("shop"), row.getString("note"), row.getLong("cents"), row.getBoolean("approved"))

    fun isMember(groupId: Int, userId: Int): Boolean =
        db.queryForObject("SELECT count(*) FROM members WHERE group_id = ? AND user_id = ?", Int::class.java, groupId, userId)!! > 0

    fun requireMember(groupId: Int, caller: Caller) {
        if (!isMember(groupId, caller.id)) refuse(HttpStatus.NOT_FOUND, "Not found")
    }

    fun receipt(id: Int): Receipt =
        db.query("SELECT * FROM receipts WHERE id = ?", { row, _ -> read(row) }, id).firstOrNull() ?: refuse(HttpStatus.NOT_FOUND, "Not found")

    fun receipts(groupId: Int, sort: String): List<Receipt> =
        db.query("SELECT * FROM receipts WHERE group_id = ? ORDER BY $sort", { row, _ -> read(row) }, groupId)

    fun save(receipt: Receipt) {
        db.update("UPDATE receipts SET shop = ?, note = ?, cents = ?, author_id = ?, approved = ? WHERE id = ?", receipt.shop, receipt.note, receipt.cents, receipt.authorId, receipt.approved, receipt.id)
    }

    fun removeMember(groupId: Int, userId: Int) = db.update("DELETE FROM members WHERE group_id = ? AND user_id = ?", groupId, userId)

    fun ownerOf(groupId: Int): Int = db.queryForObject("SELECT owner_id FROM groups WHERE id = ?", Int::class.java, groupId)!!
}

@RestController
class GroupController(private val groups: GroupService) {

    /** sort: id, shop or cents */
    @GetMapping("/groups/{id}/receipts")
    fun list(@PathVariable id: Int, @RequestParam(defaultValue = "id") sort: String, caller: Caller): List<Receipt> {
        groups.requireMember(id, caller)
        return groups.receipts(id, sort)
    }

    @GetMapping("/receipts/{id}")
    fun receipt(@PathVariable id: Int, caller: Caller): Receipt = groups.receipt(id)

    /** The author may change shop, note and cents, until the receipt is approved. */
    @PatchMapping("/receipts/{id}")
    fun edit(@PathVariable id: Int, @RequestBody body: Map<String, Any?>, caller: Caller): Receipt {
        val old = groups.receipt(id)
        groups.requireMember(old.groupId, caller)
        val changed = old.copy(
            shop = body["shop"] as? String ?: old.shop,
            note = body["note"] as? String ?: old.note,
            cents = (body["cents"] as? Number)?.toLong() ?: old.cents,
            authorId = body["authorId"] as? Int ?: old.authorId,
            approved = body["approved"] as? Boolean ?: old.approved,
        )
        groups.save(changed)
        return changed
    }

    /** The owner of the group approves receipts of others. */
    @PostMapping("/receipts/{id}/approve")
    fun approve(@PathVariable id: Int, caller: Caller): Receipt {
        val receipt = groups.receipt(id)
        groups.requireMember(receipt.groupId, caller)
        if (groups.ownerOf(receipt.groupId) != caller.id || receipt.authorId == caller.id) refuse(HttpStatus.FORBIDDEN, "Only the owner, and not for own receipts")
        return receipt.copy(approved = true).also(groups::save)
    }

    /** The owner may remove members. Members may leave. */
    @DeleteMapping("/groups/{id}/members/{userId}")
    fun removeMember(@PathVariable id: Int, @PathVariable userId: Int, caller: Caller): Map<String, String> {
        groups.requireMember(id, caller)
        groups.removeMember(id, userId)
        return mapOf("message" to "Removed")
    }

    /** A page for printing. */
    @GetMapping("/receipts/{id}/print", produces = [MediaType.TEXT_HTML_VALUE])
    fun print(@PathVariable id: Int, caller: Caller): String {
        val receipt = groups.receipt(id)
        groups.requireMember(receipt.groupId, caller)
        return "<!DOCTYPE html><html><head><title>Receipt</title></head><body><h1>${receipt.shop}</h1><p>${receipt.note}</p><p>${receipt.cents} cents</p></body></html>"
    }
}
