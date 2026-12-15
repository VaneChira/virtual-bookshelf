package com.project.bookstore.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * The clock the app reads "now" from. Code that compares times (e.g. the 15-minute window for
 * editing a reply) takes it instead of calling LocalDateTime.now(), so tests can fix the time.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
