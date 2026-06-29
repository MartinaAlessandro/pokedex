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
 * available, rather than failing the whole request. This conveniently also
 * covers the documented 5-requests-per-minute rate limit on this API.
 */
@Component
public class TranslationClient {

    private static final Logger log = LoggerFactory.getLogger(TranslationClient.class);

    private final RestClient restClient;

    public TranslationClient(RestClient.Builder restClientBuilder,
                              @Value("${funtranslations.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public Optional<String> translate(TranslationType type, String text) {
        try {
            FunTranslationResponse response = restClient.post()
                    .uri("/translate/{type}", type.getPath())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new TranslationRequest(text))
                    .retrieve()
                    .body(FunTranslationResponse.class);

            return Optional.ofNullable(response)
                    .map(FunTranslationResponse::contents)
                    .map(FunTranslationResponse.Contents::translated)
                    .filter(translated -> !translated.isBlank());
        } catch (RestClientException e) {
            log.warn("Translation request failed for type '{}': {}", type, e.getMessage());
            return Optional.empty();
        }
    }
}

