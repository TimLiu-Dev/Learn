package com.pulseorder.web

import com.ninjasquad.springmockk.MockkBean
import com.pulseorder.orders.OrderService
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.web.servlet.assertj.MockMvcTester
import java.time.Instant
import java.util.UUID

/** WORKED EXAMPLE, layer 2 in Kotlin: the same kind of test with MockK (`@MockkBean`) instead of Mockito. */
@WebMvcTest(AdminController::class)
@Import(SecurityConfig::class)
class AdminControllerTest(@Autowired val http: MockMvcTester) {

    @MockkBean
    lateinit var orders: OrderService

    @Test
    fun `an admin sees the orders of all customers`() {
        every { orders.latest() } returns
            listOf(OrderService.Summary(UUID.randomUUID(), "ana", "PAID", 2, 4_998, Instant.EPOCH))

        val response = http.get().uri("/api/admin/orders")
            .with(jwt().authorities(SimpleGrantedAuthority("ROLE_ADMIN")))

        assertThat(response).hasStatusOk().bodyJson().extractingPath("$[0].customerId").isEqualTo("ana")
    }

    // TODO: who must NOT get in? (lesson 0021)
}
