package com.truelayer.pokedex.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Exercises the real {@link RestClient} wiring (via Spring's
 * {@link MockRestServiceServer}, designed for exactly this) rather than
 * hand-mocking RestClient's fluent interfaces. The thing actually worth
 * testing here is the cache-bypass decision that {@link TranslationClient}
 * owns: does it actually skip/hit the network depending on
 * funtranslations.cache.enabled.
 */
class TranslationClientTest {

    private static final String BASE_URL = "http://fake-funtranslations";

    @Test
    void cachingEnabled_secondIdenticalRequestIsServedFromCacheNotTheNetwork() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        TranslationCache cache = new TranslationCache("PT1H", Clock.systemUTC());
        TranslationClient client = new TranslationClient(builder, BASE_URL, true, cache);

        // Only ONE expectation is set up - if the client calls the network
        // twice instead of using the cache, server.verify() below fails.
        server.expect(requestTo(BASE_URL + "/translate/yoda"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(translationResponseJson("Translated once, it was."), MediaType.APPLICATION_JSON));

        Optional<String> first = client.translate(TranslationType.YODA, "hello");
        Optional<String> second = client.translate(TranslationType.YODA, "hello");

        assertThat(first).contains("Translated once, it was.");
        assertThat(second).contains("Translated once, it was.");
        server.verify();
    }

    @Test
    void cachingDisabled_eachRequestHitsTheNetwork() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        TranslationCache cache = new TranslationCache("PT1H", Clock.systemUTC());
        TranslationClient client = new TranslationClient(builder, BASE_URL, false, cache);

        server.expect(requestTo(BASE_URL + "/translate/shakespeare"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(translationResponseJson("First response."), MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE_URL + "/translate/shakespeare"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(translationResponseJson("Second response."), MediaType.APPLICATION_JSON));

        Optional<String> first = client.translate(TranslationType.SHAKESPEARE, "hello");
        Optional<String> second = client.translate(TranslationType.SHAKESPEARE, "hello");

        // Different responses prove each call actually went over the network -
        // a cache would have returned "First response." both times.
        assertThat(first).contains("First response.");
        assertThat(second).contains("Second response.");
        server.verify();
    }

    private String translationResponseJson(String translated) {
        return """
                {"success": {"total": 1}, "contents": {"translated": "%s", "text": "hello", "translation": "yoda"}}
                """.formatted(translated);
    }
}
