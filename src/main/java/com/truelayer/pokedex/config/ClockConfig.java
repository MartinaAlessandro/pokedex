package com.truelayer.pokedex.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Exposes {@link Clock} as a Spring bean (system UTC clock in production)
 * rather than calling {@code Clock.systemUTC()} directly inside components.
 * This means any class that needs the current time - like
 * {@link com.truelayer.pokedex.client.TranslationCache} - can take a
 * {@code Clock} as a plain constructor parameter and have exactly one
 * constructor, with tests passing in a fake clock by calling that same
 * constructor directly. No second "test-only" constructor needed.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
