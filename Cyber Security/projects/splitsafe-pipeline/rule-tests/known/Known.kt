package com.splitsafe.api

// The comment names the rule that must report this line. Everything else is correct code.
class Known(private val invites: InviteRepository, private val access: AccessRules, private val log: Logger) {

    fun invite(id: Long, caller: Caller): Invite = invites.findById(id).orElseThrow() // BUG load-without-check

    fun remove(id: Long, caller: Caller) {
        val invite = invites.findById(id).orElseThrow()
        access.requireOwner(invite.groupId, caller)
        invites.delete(invite)
    }

    fun nightlyCleanup(id: Long) {
        invites.findById(id).ifPresent { invites.delete(it) }
    }

    fun newInvite(): Int {
        val inviteCode = Random().nextInt(1_000_000) // BUG weak-random
        return inviteCode
    }

    fun waitBeforeRetry(): Long {
        val pause = Random().nextInt(500)
        return 1000L + pause
    }

    fun login(user: User, token: String) {
        log.info("login user={}", user.id)
        log.info("login user={} token={}", user.id, token) // BUG secret-in-log
    }
}
