package chat;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** HS256 JSON Web Tokens with `sub` and `exp`, built by hand as in L55. */
public final class Tokens {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final byte[] secret;
    private final Duration ttl;
    private final Clock clock;

    public Tokens(byte[] secret, Duration ttl, Clock clock) {
        this.secret = secret.clone();
        this.ttl = ttl;
        this.clock = clock;
    }

    public long ttlSeconds() {
        return ttl.toSeconds();
    }

    public String issue(String user) {
        var header = JSON.createObjectNode().put("alg", "HS256").put("typ", "JWT");
        var payload = JSON.createObjectNode().put("sub", user).put("exp", clock.instant().getEpochSecond() + ttl.toSeconds());
        String signingInput = b64(header.toString()) + "." + b64(payload.toString());
        return signingInput + "." + ENCODER.encodeToString(hmac(signingInput));
    }

    public TokenCheck verify(String token) {
        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) return new TokenCheck.Bad();
        byte[] given;
        try {
            given = DECODER.decode(parts[2]);
        } catch (IllegalArgumentException e) {
            return new TokenCheck.Bad();
        }
        // The signature first: nothing inside the token is trusted until it matches.
        if (!MessageDigest.isEqual(given, hmac(parts[0] + "." + parts[1]))) return new TokenCheck.Bad();
        JsonNode header = json(parts[0]);
        JsonNode claims = json(parts[1]);
        if (header == null || !"HS256".equals(string(header, "alg")) || claims == null) return new TokenCheck.Bad();
        String user = string(claims, "sub");
        JsonNode exp = claims.get("exp");
        if (user == null || exp == null || !exp.isIntegralNumber() || !exp.canConvertToLong()) return new TokenCheck.Bad();
        if (clock.instant().getEpochSecond() >= exp.longValue()) return new TokenCheck.Expired();
        return new TokenCheck.Valid(user);
    }

    private static String b64(String text) {
        return ENCODER.encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private byte[] hmac(String text) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(text.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static JsonNode json(String part) {
        try {
            JsonNode node = JSON.readTree(new String(DECODER.decode(part), StandardCharsets.UTF_8));
            return node != null && node.isObject() ? node : null;
        } catch (IllegalArgumentException | JacksonException e) {
            return null;
        }
    }

    static String string(JsonNode object, String key) {
        JsonNode v = object.get(key);
        return v != null && v.isString() ? v.stringValue() : null;
    }
}
