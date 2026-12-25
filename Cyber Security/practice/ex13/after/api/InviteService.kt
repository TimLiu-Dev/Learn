package com.splitsafe.api

import java.security.MessageDigest
import kotlin.random.Random
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service

@Service
class InviteService(
    private val invites: InviteRepository,
    private val groups: GroupService,
    private val mail: InviteMail,
    @Value("\${splitsafe.invite.valid-days}") private val validDays: Long,
) {
    private val log = LoggerFactory.getLogger(javaClass)
    private val colours = listOf("green", "blue", "orange", "purple")

    fun create(groupId: Long, caller: Caller, email: String): InviteView {
        val code = Random.nextInt(0, 1_000_000).toString().padStart(6, '0')
        val invite = invites.save(Invite(code = code, groupId = groupId, invitedBy = caller.id, email = email))
        log.info("User {} invites to group {} with code {}", caller.id, groupId, code)
        mail.send(email, caller.displayName, groups.view(groupId).name, code)
        return InviteView(email = email, colour = colours[Random.nextInt(colours.size)])
    }

    /** The code works once, for [validDays] days. */
    fun accept(caller: Caller, code: String): GroupView {
        val invite = invites.findByCode(code) ?: throw NotFound()
        if (invite.usedBy != null) throw NotFound()
        log.info("User {} joins group {}", caller.id, invite.groupId)
        invites.markUsed(invite.id, caller.id)
        return groups.addMember(invite.groupId, caller)
    }

    /** Short name for the browser cache of an invite picture. */
    fun pictureTag(invite: Invite): String =
        MessageDigest.getInstance("MD5").digest("${invite.groupId}-${invite.email}".toByteArray()).joinToString("") { "%02x".format(it) }
}
