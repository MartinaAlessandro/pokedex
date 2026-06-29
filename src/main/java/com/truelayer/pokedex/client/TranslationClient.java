package com.truelayer.pokedex.client;

import com.truelayer.pokedex.dto.FunTranslationResponse;
import com.truelayer.pokedex.dto.TranslationRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

/**
 * Wrapper around the FunTranslations API (POST /translate/{yoda|shakespeare},
 * JSON body {"text": "..."}). Any failure here - a 400/405/429 from upstream,
 * a timeout, a malformed response - is swallowed and surfaced as an empty
 * Optional rather than an exception - per the brief, the caller falls back
 * to the standard description when "for whatever reason" a translation isn't
 * available, rather than failing the whole request.
 *
 * Owns the {@code funtranslations.cache.enabled} feature flag: this is the
 * orchestrator deciding whether to consult/populate the cache at all, while
 * {@link TranslationCache} itself just knows how to be a cache.
 */
@Component
public class TranslationClient {

    private static final Logger log = LoggerFactory.getLogger(TranslationClient.class);

    private final RestClient restClient;
    private final TranslationCache cache;
    private final boolean cacheEnabled;

    public TranslationClient(RestClient.Builder restClientBuilder,
                              @Value("${funtranslations.base-url}") String baseUrl,
                              @Value("${funtranslations.cache.enabled:true}") boolean cacheEnabled,
                              TranslationCache cache) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
        this.cache = cache;
        this.cacheEnabled = cacheEnabled;
    }

    public Optional<String> translate(TranslationType type, String text) {
        if (cacheEnabled) {
            Optional<String> cached = cache.get(type, text);
            if (cached.isPresent()) {
                log.debug("Translation cache hit for type '{}'", type);
                return cached;
            }
        }

        try {
            FunTranslationResponse response = restClient.post()
                    .uri("/translate/{type}", type.getPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new TranslationRequest(text))
                    .retrieve()
                    .body(FunTranslationResponse.class);

            Optional<String> translated = Optional.ofNullable(response)
                    .map(FunTranslationResponse::contents)
                    .map(FunTranslationResponse.Contents::translated)
                    .filter(t -> !t.isBlank());

            if (cacheEnabled) {
                translated.ifPresent(t -> cache.put(type, text, t));
            }
            return translated;
        } catch (RestClientException e) {
            log.warn("Translation request failed for type '{}': {}", type, e.getMessage());
            return Optional.empty();
        }
    }
}


