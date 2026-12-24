package com.pulseorder.solution.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import com.pulseorder.orders.OrderErrors;
import com.pulseorder.orders.OrderService;
import com.pulseorder.payment.PaymentClient;
import com.pulseorder.web.OrderController;
import com.pulseorder.web.SecurityConfig;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderApiSolutionTest {
    static final String GOOD_BODY = "{\"items\": [{\"sku\": \"TEA-1\", \"quantity\": 1}]}";

    @Autowired MockMvcTester http;
    @MockitoBean OrderService orders;

    private MvcTestResult post(String body) {
        return http.post().uri("/api/orders").with(jwt().jwt(t -> t.subject("ana"))).header("Idempotency-Key", "k")
                .contentType(MediaType.APPLICATION_JSON).content(body).exchange();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', value = {
            "{\"items\": []}                                      | items",
            "{}                                                   | items",
            "{\"items\": [{\"sku\": \"TEA-1\", \"quantity\": 0}]}   | items[0].quantity",
            "{\"items\": [{\"sku\": \"TEA-1\", \"quantity\": 100}]} | items[0].quantity",
            "{\"items\": [{\"sku\": \"TEA-1\"}]}                    | items[0].quantity",
            "{\"items\": [{\"sku\": \" \", \"quantity\": 1}]}       | items[0].sku",
    })
    void anInvalidBodyIsRejectedAndNamesTheField(String body, String field) {
        assertThat(post(body)).hasStatus(400)
                .hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyJson().extractingPath("$.errors").asMap().containsKey(field);
        verifyNoInteractions(orders);
    }

    @Test
    void theSameSkuTwiceIsAddedUp() {
        post("{\"items\": [{\"sku\": \"a\", \"quantity\": 2}, {\"sku\": \"a\", \"quantity\": 3}], \"promoCode\": \"X\"}");

        verify(orders).place("ana", "k", new TreeMap<>(Map.of("a", 5)), "X");
    }

    @Test
    void theIdempotencyKeyIsRequired() {
        assertThat(http.post().uri("/api/orders").with(jwt()).contentType(MediaType.APPLICATION_JSON).content(GOOD_BODY))
                .hasStatus(400);
    }

    @Test
    void withoutTokenNothingWorks() {
        assertThat(http.post().uri("/api/orders").header("Idempotency-Key", "k")
                .contentType(MediaType.APPLICATION_JSON).content(GOOD_BODY)).hasStatus(401);
        assertThat(http.get().uri("/api/orders/{id}", UUID.randomUUID())).hasStatus(401);
        verifyNoInteractions(orders);
    }

    static Stream<Arguments> serviceErrors() {
        return Stream.of(
                Arguments.of(new OrderErrors.InvalidField("promoCode", "unknown"), 400),
                Arguments.of(new PaymentClient.Declined(), 402),
                Arguments.of(new OrderErrors.OutOfStock("TEA-1"), 409),
                Arguments.of(new OptimisticLockingFailureException("too many buyers"), 409),
                Arguments.of(new PaymentClient.Unavailable(null), 503));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("serviceErrors")
    void eachErrorHasItsStatus(RuntimeException error, int status) {
        when(orders.place(any(), any(), any(), any())).thenThrow(error);

        assertThat(post(GOOD_BODY)).hasStatus(status).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
    }

    @Test
    void aMissingOrderIs404() {
        when(orders.find(any(), any())).thenThrow(new OrderErrors.NotFound(UUID.randomUUID()));

        assertThat(http.get().uri("/api/orders/{id}", UUID.randomUUID()).with(jwt())).hasStatus(404);
    }
}
