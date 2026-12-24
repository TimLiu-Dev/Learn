package com.pulseorder.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

/** WORKED EXAMPLE, layer 4: outgoing HTTP (lesson 0029). The payment provider is played by MockRestServiceServer. */
@RestClientTest(PaymentClient.class)
class PaymentClientTest {

    @Autowired MockRestServiceServer provider;
    @Autowired PaymentClient payments;

    @Test
    void returnsThePaymentIdOfTheProvider() {
        provider.expect(requestTo("http://payments.test/payments")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"paymentId\": \"pay_1\"}", MediaType.APPLICATION_JSON));

        assertThat(payments.charge("ana:key-1", 4_998)).isEqualTo("pay_1");
    }

    // TODO: what exactly is sent (body and headers), and how 402, 500 and a lost connection are reported
}
