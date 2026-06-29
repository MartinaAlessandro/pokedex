package com.truelayer.pokedex.client;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class TranslationCacheTest {

    @Test
    void getReturnsEmptyWhenCacheIsDisabled() {
        TranslationCache cache = new TranslationCache(false, "PT1H", Clock.systemUTC());

        cache.put(TranslationType.YODA, "hello", "Hello, hmm.");

        assertThat(cache.get(TranslationType.YODA, "hello")).isEmpty();
        assertThat(cache.isEnabled()).isFalse();
    }

    @Test
    void cachesAndReturnsValueWithinTtl() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        TranslationCache cache = new TranslationCache(true, "PT10M", clock);

        cache.put(TranslationType.SHAKESPEARE, "hello", "Good morrow.");
        clock.advanceBy(Duration.ofMinutes(5));

        assertThat(cache.get(TranslationType.SHAKESPEARE, "hello")).contains("Good morrow.");
    }

    @Test
    void expiresEntryAfterTtlElapses() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        TranslationCache cache = new TranslationCache(true, "PT10M", clock);

        cache.put(TranslationType.YODA, "hello", "Hello, hmm.");
        clock.advanceBy(Duration.ofMinutes(11));

        assertThat(cache.get(TranslationType.YODA, "hello")).isEmpty();
    }

    @Test
    void evictsExpiredEntryFromUnderlyingStorageOnRead() {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        TranslationCache cache = new TranslationCache(true, "PT10M", clock);

        cache.put(TranslationType.YODA, "hello", "Hello, hmm.");
        assertThat(cache.size()).isEqualTo(1);

        clock.advanceBy(Duration.ofMinutes(11));
        cache.get(TranslationType.YODA, "hello");

        assertThat(cache.size()).isZero();
    }

    @Test
    void cacheKeyDistinguishesByTranslationType() {
        TranslationCache cache = new TranslationCache(true, "PT1H", Clock.systemUTC());

        cache.put(TranslationType.YODA, "hello", "Hello, hmm.");

        assertThat(cache.get(TranslationType.SHAKESPEARE, "hello")).isEmpty();
    }

    @Test
    void puttingIsANoOpWhenDisabled() {
        TranslationCache cache = new TranslationCache(false, "PT1H", Clock.systemUTC());

        cache.put(TranslationType.SHAKESPEARE, "anything", "should not be stored");

        assertThat(cache.get(TranslationType.SHAKESPEARE, "anything")).isEmpty();
    }

    /**
     * A {@link Clock} whose {@code instant()} can be advanced on demand, so TTL
     * expiry can be exercised deterministically without sleeping the test thread.
     */
    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        void advanceBy(Duration duration) {
            instant = instant.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException("Not needed for these tests");
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
