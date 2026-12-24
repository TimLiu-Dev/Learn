package com.pulseorder;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class PulseOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(PulseOrderApplication.class, args);
    }

    /** Injected instead of calling Instant.now(), so a test can fix the time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
