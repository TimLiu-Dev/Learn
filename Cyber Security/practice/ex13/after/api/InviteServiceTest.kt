package com.splitsafe.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InviteServiceTest {
    private val testUser = TestCaller(id = 1, password = "test-password-123")

    @Test
    fun `an invited user joins the group`() {
        val app = TestApp()
        app.invites.create(groupId = 7, caller = testUser, email = "ben@splitsafe.test")
        app.invites.accept(TestCaller(id = 2, password = "test-password-456"), app.mail.lastCode())
        assertEquals(listOf(1L, 2L), app.groups.membersOf(7))
    }
}
