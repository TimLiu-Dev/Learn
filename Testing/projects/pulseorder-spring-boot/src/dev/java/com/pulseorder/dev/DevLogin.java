package com.pulseorder.dev;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/** Stands in for an identity provider: POST /dev/login {"username","password"} gives {"token"}. */
@RestController
@Profile("dev")
class DevLogin {
    record Login(String username, String password) {}
    record DemoUser(String password, String role) {}

    static final Map<String, DemoUser> USERS = Map.of(
            "ana", new DemoUser("ana-pass", "CUSTOMER"),
            "bo", new DemoUser("bo-pass", "CUSTOMER"),
            "admin", new DemoUser("admin-pass", "ADMIN"));

    private final JwtEncoder encoder;

    DevLogin(@Value("${pulseorder.jwt.secret}") String secret) {
        encoder = NimbusJwtEncoder.withSecretKey(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256")).build();
    }

    @Bean
    @Order(0) // looked at before the rules of the real API
    SecurityFilterChain devEndpoints(HttpSecurity http) {
        return http.securityMatcher("/dev/**").csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
    }

    @PostMapping("/dev/login")
    Map<String, String> login(@RequestBody Login login) {
        DemoUser user = USERS.get(String.valueOf(login.username()));
        if (user == null || !user.password().equals(login.password())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return Map.of("token", token(login.username(), user.role()));
    }

    private String token(String username, String role) {
        var claims = JwtClaimsSet.builder().subject(username).claim("roles", List.of(role))
                .issuedAt(Instant.now()).expiresAt(Instant.now().plus(Duration.ofHours(12))).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    @EventListener(ApplicationReadyEvent.class)
    void printTokens() {
        var text = new StringBuilder("\nDEV SERVER, not for production. Tokens for 12 hours:\n");
        USERS.forEach((name, user) -> text.append("  %-5s (password %s): %s%n".formatted(name, user.password(), token(name, user.role()))));
        LoggerFactory.getLogger(DevLogin.class).info("{}", text);
    }
}
