package com.pulseorder.solution.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.pulseorder.support.LocalPostgres;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/** jwt() in the web slices skips the token check. This test sends really signed tokens through the whole chain. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(LocalPostgres.class)
class RealTokenSolutionTest {
    @Autowired MockMvcTester http;
    @Value("${pulseorder.jwt.secret}") String secret;

    private static String token(String secret, String role, Instant expires) {
        var key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var claims = JwtClaimsSet.builder().subject("someone").claim("roles", List.of(role))
                .issuedAt(expires.minusSeconds(3_600)).expiresAt(expires).build();
        return NimbusJwtEncoder.withSecretKey(key).build()
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private int adminListWith(String token) {
        return http.get().uri("/api/admin/orders").header("Authorization", "Bearer " + token)
                .exchange().getResponse().getStatus();
    }

    @Test
    void theRolesClaimDecides() {
        var later = Instant.now().plusSeconds(600);
        assertThat(adminListWith(token(secret, "ADMIN", later))).isEqualTo(200);
        assertThat(adminListWith(token(secret, "CUSTOMER", later))).isEqualTo(403);
    }

    @Test
    void anExpiredOrForgedTokenIsRejected() {
        assertThat(adminListWith(token(secret, "ADMIN", Instant.now().minusSeconds(600)))).isEqualTo(401);
        assertThat(adminListWith(token("another-secret-with-32-characters!", "ADMIN", Instant.now().plusSeconds(600)))).isEqualTo(401);
    }
}
