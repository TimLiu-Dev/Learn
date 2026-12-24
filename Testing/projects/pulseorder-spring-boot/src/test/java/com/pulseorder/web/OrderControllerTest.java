package com.pulseorder.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.pulseorder.orders.OrderEntity;
import com.pulseorder.orders.OrderService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * WORKED EXAMPLE, layer 2: web slice (lesson 0027). Starts only the web part of Spring: routing, JSON, validation,
 * security and error handling. The service behind it is a mock, so no database is needed.
 */
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class) // use the real security rules, not Spring's defaults
class OrderControllerTest {

    @Autowired MockMvcTester http;
    @MockitoBean OrderService orders;

    @Test
    void placesAnOrderForTheUserInTheToken() {
        when(orders.place(eq("ana"), eq("key-1"), any(), any()))
                .thenReturn(new OrderEntity("ana", "key-1", List.of(), 4_998, Instant.EPOCH));

        var response = http.post().uri("/api/orders")
                .with(jwt().jwt(token -> token.subject("ana"))) // a fake, already checked token
                .header("Idempotency-Key", "key-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"items": [{"sku": "TEA-1", "quantity": 2}], "promoCode": null}
                        """);

        assertThat(response).hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.totalCents").isEqualTo(4_998);
    }

    // TODO: no token (401), invalid bodies (400 with the field name), and every error of the service (402, 404, 409, 503)
}
