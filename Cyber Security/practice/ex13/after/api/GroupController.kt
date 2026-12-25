package com.splitsafe.api

import org.springframework.web.bind.annotation.*

@RestController
class GroupController(
    private val groups: GroupService,
    private val receipts: ReceiptRepository,
    private val invites: InviteService,
) {
    @GetMapping("/groups/{id}")
    fun details(@PathVariable id: Long, caller: Caller): GroupView {
        groups.requireMember(caller, id)
        return groups.view(id)
    }

    @GetMapping("/groups/{id}/receipts")
    fun list(@PathVariable id: Long, @RequestParam(defaultValue = "date") sort: String, caller: Caller): List<ReceiptView> {
        groups.requireMember(caller, id)
        return receipts.findByGroup(id, sort)
    }

    @PostMapping("/groups/{id}/invites")
    fun invite(@PathVariable id: Long, @RequestBody body: InviteRequest, caller: Caller): InviteView {
        groups.requireMember(caller, id)
        return invites.create(id, caller, body.email)
    }

    @PostMapping("/groups/join")
    fun join(@RequestBody body: JoinRequest, caller: Caller): GroupView {
        return invites.accept(caller, body.code)
    }
}
