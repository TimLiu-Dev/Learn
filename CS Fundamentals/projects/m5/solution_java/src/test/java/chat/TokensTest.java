package chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class TokensTest {
    private final byte[] secret = "test-secret-32-bytes-long-000000".getBytes(StandardCharsets.UTF_8);
    private final Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();

    private Tokens at(long epochSecond) {
        return new Tokens(secret, Duration.ofSeconds(60), Clock.fixed(Instant.ofEpochSecond(epochSecond), ZoneOffset.UTC));
    }

    @Test
    void aFreshTokenIsValidUntilExp() {
        String token = at(1_000).issue("alice");
        assertEquals(new TokenCheck.Valid("alice"), at(1_059).verify(token));
        assertInstanceOf(TokenCheck.Expired.class, at(1_060).verify(token));
    }

    @Test
    void anEditedPayloadFailsTheSignatureCheck() {
        String[] p = at(1_000).issue("alice").split("\\.");
        String forged = p[0] + "." + b64.encodeToString("{\"sub\":\"bob\",\"exp\":9999999999}".getBytes()) + "." + p[2];
        assertInstanceOf(TokenCheck.Bad.class, at(1_000).verify(forged));
    }

    @Test
    void algNoneAnotherKeyAndGarbageAreRejected() {
        String token = at(1_000).issue("alice");
        String none = b64.encodeToString("{\"alg\":\"none\"}".getBytes()) + "." + token.split("\\.")[1] + ".";
        var other = new Tokens("another key".getBytes(), Duration.ofSeconds(60), Clock.systemUTC());
        assertInstanceOf(TokenCheck.Bad.class, at(1_000).verify(none));
        assertInstanceOf(TokenCheck.Bad.class, other.verify(token));
        assertInstanceOf(TokenCheck.Bad.class, at(1_000).verify("not-a-token"));
        assertInstanceOf(TokenCheck.Bad.class, at(1_000).verify("a.b.c"));
    }
}
