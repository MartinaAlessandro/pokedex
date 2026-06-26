package com.truelayer.pokedex.service;

import com.truelayer.pokedex.client.PokeApiClient;
import com.truelayer.pokedex.dto.PokemonResponse;
import com.truelayer.pokedex.dto.PokemonSpeciesDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PokemonService {

    private static final String DEFAULT_DESCRIPTION = "No description available.";

    private final PokeApiClient pokeApiClient;

    public PokemonService(PokeApiClient pokeApiClient) {
        this.pokeApiClient = pokeApiClient;
    }

    public PokemonResponse getPokemon(String name) {
        PokemonSpeciesDto species = pokeApiClient.fetchSpecies(name);
        return toResponse(species, extractStandardDescription(species));
    }

    private String extractStandardDescription(PokemonSpeciesDto species) {
        List<PokemonSpeciesDto.FlavorTextEntry> entries = species.flavorTextEntries();
        if (entries == null) {
            return DEFAULT_DESCRIPTION;
        }
        return entries.stream()
                .filter(entry -> entry.language() != null && "en".equals(entry.language().name()))
                .findFirst()
                .map(entry -> cleanFlavorText(entry.flavorText()))
                .orElse(DEFAULT_DESCRIPTION);
    }

    // PokéAPI flavor text contains literal newlines/form-feeds used for
    // in-game line wrapping - not useful in a JSON API response.
    private String cleanFlavorText(String flavorText) {
        return flavorText.replace("\n", " ").replace("\f", " ").trim();
    }

    private PokemonResponse toResponse(PokemonSpeciesDto species, String description) {
        String habitatName = species.habitat() != null ? species.habitat().name() : null;
        return new PokemonResponse(species.name(), description, habitatName, species.isLegendary());
    }
}
