package com.truelayer.pokedex.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Mirrors the subset of PokéAPI's {@code /pokemon-species/{name}} response
 * that this service actually needs. {@code @JsonIgnoreProperties(ignoreUnknown = true)}
 * is used throughout so we don't break if PokéAPI adds new fields.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PokemonSpeciesDto(
        String name,
        Habitat habitat,
        @JsonProperty("is_legendary") boolean isLegendary,
        @JsonProperty("flavor_text_entries") List<FlavorTextEntry> flavorTextEntries
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Habitat(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Language(String name) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FlavorTextEntry(
            @JsonProperty("flavor_text") String flavorText,
            Language language
    ) {
    }
}
