package com.truelayer.pokedex.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The shape returned by both API endpoints. {@code habitat} may be {@code null}
 * for the handful of Pokémon PokéAPI doesn't assign a habitat to (e.g. some
 * event/mythical species).
 */
public record PokemonResponse(
        String name,
        String description,
        String habitat,
        @JsonProperty("isLegendary") boolean isLegendary
) {
}
