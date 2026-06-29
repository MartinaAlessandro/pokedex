package com.truelayer.pokedex;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

@SpringBootApplication
public class PokedexApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(PokedexApiApplication.class, args);
    }

    // Exposed as a bean (system UTC clock in production) rather than called
    // directly inside components, so any class that needs the current time -
    // like TranslationCache - can take a Clock as a plain constructor
    // parameter and have exactly one constructor; tests pass in a fake clock
    // by calling that same constructor directly, no second "test-only"
    // constructor needed.
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
