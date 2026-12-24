package com.pulseorder.solution.web

import com.ninjasquad.springmockk.MockkBean
import com.pulseorder.orders.OrderErrors
import com.pulseorder.orders.OrderService
import com.pulseorder.web.AdminController
import com.pulseorder.web.SecurityConfig
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.assertj.MockMvcTester
import java.util.UUID

@WebMvcTest(AdminController::class)
@Import(SecurityConfig::class)
class AdminApiSolutionTest(@Autowired val http: MockMvcTester) {

    @MockkBean(relaxed = true)
    lateinit var orders: OrderService

    private val id = UUID.randomUUID()
    private fun role(name: String) = jwt().authorities(SimpleGrantedAuthority("ROLE_$name"))

    @Test
    fun `a customer gets 403 for reading and for cancelling`() {
        assertThat(http.get().uri("/api/admin/orders").with(role("CUSTOMER"))).hasStatus(403)
        assertThat(http.post().uri("/api/admin/orders/$id/cancel").with(role("CUSTOMER"))).hasStatus(403)
        verify(exactly = 0) { orders.latest() }
        verify(exactly = 0) { orders.cancel(any()) }
    }

    @Test
    fun `without a token the answer is 401`() {
        assertThat(http.get().uri("/api/admin/orders")).hasStatus(401)
    }

    @Test
    fun `cancelling twice is a conflict`() {
        every { orders.cancel(id) } throws OrderErrors.AlreadyCancelled(id)

        assertThat(http.post().uri("/api/admin/orders/$id/cancel").with(role("ADMIN"))).hasStatus(409)
    }
}
