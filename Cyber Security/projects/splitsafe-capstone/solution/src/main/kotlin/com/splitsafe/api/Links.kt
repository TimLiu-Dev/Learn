package com.splitsafe.api

import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.*
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.HexFormat

/** What a visitor may see. A type of its own, so that a new field in Balance never becomes public by accident. */
data class PublicBalance(val name: String, val cents: Long)

/** Counts unknown links for each address. In memory: with several servers, each one counts alone. */
@Component
class UnknownLinks {
    private val misses = HashMap<String, ArrayDeque<Long>>()

    @Synchronized fun tooMany(ip: String, now: Long): Boolean = recent(ip, now).size >= LIMIT

    @Synchronized fun add(ip: String, now: Long) {
        misses.values.removeIf { it.isEmpty() || it.last() <= now - MINUTE }   // forget old addresses, or the map grows for ever
        misses.getOrPut(ip, ::ArrayDeque).addLast(now)
    }

    private fun recent(ip: String, now: Long): ArrayDeque<Long> {
        val own = misses[ip] ?: return ArrayDeque()
        while (own.isNotEmpty() && own.first() <= now - MINUTE) own.removeFirst()
        return own
    }

    private companion object { const val LIMIT = 20; const val MINUTE = 60_000L }
}

@RestController
class LinkController(private val groups: GroupService, private val db: JdbcTemplate, private val events: Events, private val unknown: UnknownLinks) {
    private val random = SecureRandom()

    @PostMapping("/groups/{id}/links")
    fun create(@PathVariable id: Int, caller: Caller, request: HttpServletRequest): Map<String, Any> {
        requireOwner(id, caller)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(ByteArray(16).also(random::nextBytes))
        val expires = System.currentTimeMillis() + WEEK
        db.update("INSERT INTO links VALUES (?, ?, ?)", hash(token), id, expires)
        events.record("link_created", "user ${caller.id}", request.remoteAddr, "ok")
        return mapOf("token" to token, "expiresAt" to expires)
    }

    @DeleteMapping("/groups/{id}/links")
    fun withdraw(@PathVariable id: Int, caller: Caller, request: HttpServletRequest): Map<String, String> {
        requireOwner(id, caller)
        db.update("DELETE FROM links WHERE group_id = ?", id)
        events.record("link_withdrawn", "user ${caller.id}", request.remoteAddr, "ok")
        return mapOf("message" to "Withdrawn")
    }

    @GetMapping("/links/{token}")
    fun open(@PathVariable token: String, request: HttpServletRequest): ResponseEntity<Map<String, Any>> {
        val now = System.currentTimeMillis()
        if (unknown.tooMany(request.remoteAddr, now)) refuse(HttpStatus.TOO_MANY_REQUESTS, "Try again later")
        val group = db.queryForList("SELECT group_id FROM links WHERE token_hash = ? AND expires_at > ?", Int::class.java, hash(token), now).firstOrNull()
        if (group == null) {
            unknown.add(request.remoteAddr, now)
            refuse(HttpStatus.NOT_FOUND, "Not found")
        }
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").header("Referrer-Policy", "no-referrer")
            .body(mapOf("name" to groups.nameOf(group), "balances" to groups.balances(group).map { PublicBalance(it.name, it.cents) }))
    }

    private fun requireOwner(id: Int, caller: Caller) {
        groups.requireMember(id, caller)
        if (groups.ownerOf(id) != caller.id) refuse(HttpStatus.FORBIDDEN, "Only the owner")
    }

    private fun hash(token: String) = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.toByteArray()))

    private companion object { const val WEEK = 7 * 24 * 60 * 60_000L }
}
