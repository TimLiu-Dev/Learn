package com.pulseorder.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Calls the payment provider: POST {base-url}/payments. */
@Component
public class PaymentClient {
    record ChargeRequest(long amountCents) {}
    record ChargeResponse(String paymentId) {}

    /** The provider said no (402). Trying again will not help. */
    public static class Declined extends RuntimeException {
        public Declined() { super("The payment was declined"); }
    }

    /** The provider is broken or unreachable. Trying again later may help. */
    public static class Unavailable extends RuntimeException {
        public Unavailable(Throwable cause) { super("The payment provider is unavailable", cause); }
    }

    private final RestClient http;

    PaymentClient(RestClient.Builder builder, @Value("${pulseorder.payment.base-url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    /**
     * Charges once per key: the provider ignores a repeated key, so a retry cannot charge twice.
     *
     * @return the payment id of the provider
     */
    public String charge(String idempotencyKey, long amountCents) {
        try {
            ChargeResponse response = http.post().uri("/payments")
                    .header("Idempotency-Key", idempotencyKey)
                    .body(new ChargeRequest(amountCents))
                    .retrieve()
                    .onStatus(PaymentClient::isDeclined, (request, answer) -> { throw new Declined(); })
                    .body(ChargeResponse.class);
            return response.paymentId();
        } catch (RestClientException e) { // other 4xx and 5xx answers, timeouts, connection errors
            throw new Unavailable(e);
        }
    }

    private static boolean isDeclined(HttpStatusCode status) {
        return status.isSameCodeAs(HttpStatus.PAYMENT_REQUIRED);
    }
}
