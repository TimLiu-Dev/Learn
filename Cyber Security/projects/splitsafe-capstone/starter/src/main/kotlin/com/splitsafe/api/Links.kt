package com.splitsafe.api

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.*

/**
 * Part A: links that show the balances of a group, without login.
 *
 * R1. Only the owner of a group creates links. Members get 403, strangers get 404.
 * R2. A link contains at least 128 random bits, in letters, digits, - and _. The database never contains the token itself.
 * R3. A link is valid for 7 days. After that: 404.
 * R4. The owner withdraws all links of the group with one request. After that: 404. Links of other groups stay.
 * R5. A visitor sees the name of the group, and for each member only name and cents. Nothing else.
 * R6. After 20 requests with unknown links from one address within a minute, the answer is 429. The address is
 *     request.remoteAddr. Everybody can invent a header such as X-Forwarded-For.
 * R7. The answer to a visitor has the headers Cache-Control: no-store and Referrer-Policy: no-referrer.
 */
@RestController
class LinkController(private val groups: GroupService) {

    /** Answer: {"token": "...", "expiresAt": milliseconds} */
    @PostMapping("/groups/{id}/links")
    fun create(@PathVariable id: Int, caller: Caller): Map<String, Any> = refuse(HttpStatus.NOT_IMPLEMENTED, "Part A")

    /** Answer: {"message": "Withdrawn"} */
    @DeleteMapping("/groups/{id}/links")
    fun withdraw(@PathVariable id: Int, caller: Caller): Map<String, String> = refuse(HttpStatus.NOT_IMPLEMENTED, "Part A")

    /** Answer: {"name": "Berlin trip", "balances": [{"name": "Ana", "cents": 6575}, ...]} */
    @GetMapping("/links/{token}")
    fun open(@PathVariable token: String): Map<String, Any> = refuse(HttpStatus.NOT_IMPLEMENTED, "Part A")
}
