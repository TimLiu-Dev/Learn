package com.pulseorder.solution.payment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import com.pulseorder.payment.PaymentClient;
import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(PaymentClient.class)
class PaymentClientSolutionTest {
    @Autowired MockRestServiceServer provider;
    @Autowired PaymentClient payments;

    @Test
    void sendsTheAmountAndTheIdempotencyKey() {
        provider.expect(requestTo("http://payments.test/payments"))
                .andExpect(header("Idempotency-Key", "ana:key-1"))
                .andExpect(content().json("{\"amountCents\": 4998}"))
                .andRespond(withSuccess("{\"paymentId\": \"pay_1\"}", MediaType.APPLICATION_JSON));

        payments.charge("ana:key-1", 4_998);

        provider.verify();
    }

    @Test
    void a402MeansDeclined() {
        provider.expect(anything()).andRespond(withStatus(HttpStatus.PAYMENT_REQUIRED));

        assertThatThrownBy(() -> payments.charge("k", 1)).isInstanceOf(PaymentClient.Declined.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 500, 503})
    void otherErrorsMeanTryAgainLater(int status) {
        provider.expect(anything()).andRespond(withStatus(HttpStatus.valueOf(status)));

        assertThatThrownBy(() -> payments.charge("k", 1)).isInstanceOf(PaymentClient.Unavailable.class);
    }

    @Test
    void aLostConnectionMeansTryAgainLater() {
        provider.expect(anything()).andRespond(withException(new IOException("connection reset")));

        assertThatThrownBy(() -> payments.charge("k", 1)).isInstanceOf(PaymentClient.Unavailable.class);
    }
}
