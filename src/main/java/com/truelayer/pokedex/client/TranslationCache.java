package com.truelayer.pokedex.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A small in-memory, TTL-based cache for translation results.
 *
 * Translating the same text with the same {@link TranslationType} always
 * produces the same output, so caching is safe - and it meaningfully reduces
 * calls against FunTranslations' strict 5-requests-per-minute limit (see the
 * /pokemon/translated/{name} flow in PokemonService).
 *
 * Toggle with {@code funtranslations.cache.enabled}; entries expire after
 * {@code funtranslations.cache.ttl} (ISO-8601 duration, e.g. {@code PT1H}).
 *
 * For a multi-instance production deployment this would be swapped for a
 * shared cache (e.g. Redis) so all instances benefit from the same entries -
 * see the README. A plain {@code ConcurrentHashMap} with no eviction beyond
 * TTL is enough for a single instance / take-home-challenge scope.
 */
@Component
public class TranslationCache {

    private final boolean enabled;
    private final Duration ttl;
    private final Clock clock;
    private final Map<String, CacheEntry> entries = new ConcurrentHashMap<>();

    // Explicitly marked: this class has a second, package-private constructor
    // (below) used only by tests to inject a controllable Clock. With two
    // constructors and no @Autowired, Spring can't tell which one to use for
    // the bean and fails with "No default constructor found" - this
    // annotation removes the ambiguity.
    @Autowired
    public TranslationCache(@Value("${funtranslations.cache.enabled:true}") boolean enabled,
                             @Value("${funtranslations.cache.ttl:PT1H}") String ttl) {
        this(enabled, Duration.parse(ttl), Clock.systemUTC());
    }

    // Package-private constructor used by tests to inject a fixed/advanceable Clock,
    // so TTL expiry can be tested without sleeping the test thread.
    TranslationCache(boolean enabled, Duration ttl, Clock clock) {
        this.enabled = enabled;
        this.ttl = ttl;
        this.clock = clock;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Optional<String> get(TranslationType type, String text) {
        if (!enabled) {
            return Optional.empty();
        }
        CacheEntry entry = entries.get(key(type, text));
        if (entry == null || entry.isExpired(clock)) {
            return Optional.empty();
        }
        return Optional.of(entry.translated());
    }

    public void put(TranslationType type, String text, String translated) {
        if (!enabled) {
            return;
        }
        entries.put(key(type, text), new CacheEntry(translated, clock.instant().plus(ttl)));
    }

    private String key(TranslationType type, String text) {
        return type.getPath() + "::" + text;
    }

    private record CacheEntry(String translated, Instant expiresAt) {
        boolean isExpired(Clock clock) {
            return clock.instant().isAfter(expiresAt);
        }
    }
}
