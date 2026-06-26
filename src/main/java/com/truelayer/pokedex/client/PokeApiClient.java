package com.truelayer.pokedex.client;

import com.truelayer.pokedex.dto.PokemonSpeciesDto;
import com.truelayer.pokedex.exception.PokemonNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Thin wrapper around PokéAPI's pokemon-species resource. Keeping this as its
 * own class (rather than inlining RestClient calls in the service) makes the
 * service layer trivially testable with a mock.
 */
@Component
public class PokeApiClient {

    private final RestClient restClient;

    public PokeApiClient(RestClient.Builder restClientBuilder,
                          @Value("${pokeapi.base-url}") String baseUrl) {
        this.restClient = restClientBuilder.baseUrl(baseUrl).build();
    }

    public PokemonSpeciesDto fetchSpecies(String pokemonName) {
        try {
            return restClient.get()
                    .uri("/pokemon-species/{name}", pokemonName.toLowerCase())
                    .retrieve()
                    .body(PokemonSpeciesDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new PokemonNotFoundException(pokemonName);
        }
    }
}
