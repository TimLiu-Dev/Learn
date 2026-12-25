package com.splitsafe.api;

import java.security.MessageDigest;
import javax.crypto.Mac;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** The payment company calls this address when a payment is finished. */
@RestController
class PaymentWebhook {
    private final Mac mac;
    private final PaymentService payments;

    PaymentWebhook(WebhookKey key, PaymentService payments) {
        this.mac = key.newMac();
        this.payments = payments;
    }

    @PostMapping("/webhooks/payment")
    ResponseEntity<Void> receive(@RequestHeader("X-Signature") String signature, @RequestBody byte[] body) {
        if (!isValid(signature, body)) return ResponseEntity.status(401).build();
        payments.apply(PaymentEvent.parse(body));
        return ResponseEntity.ok().build();
    }

    private synchronized boolean isValid(String signature, byte[] body) {
        byte[] expected = Hex.encode(mac.doFinal(body));
        return MessageDigest.isEqual(expected, signature.getBytes());
    }
}
