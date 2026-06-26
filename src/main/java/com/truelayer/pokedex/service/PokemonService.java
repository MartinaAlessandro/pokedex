package com.truelayer.pokedex.service;

import com.truelayer.pokedex.client.PokeApiClient;
import com.truelayer.pokedex.client.TranslationClient;
import com.truelayer.pokedex.client.TranslationType;
import com.truelayer.pokedex.dto.PokemonResponse;
import com.truelayer.pokedex.dto.PokemonSpeciesDto;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PokemonService {

    private static final String DEFAULT_DESCRIPTION = "No description available.";
    private static final String CAVE_HABITAT = "cave";

    private final PokeApiClient pokeApiClient;
    private final TranslationClient translationClient;

    public PokemonService(PokeApiClient pokeApiClient, TranslationClient translationClient) {
        this.pokeApiClient = pokeApiClient;
        this.translationClient = translationClient;
    }

    public PokemonResponse getPokemon(String name) {
        PokemonSpeciesDto species = pokeApiClient.fetchSpecies(name);
        return toResponse(species, extractStandardDescription(species));
    }

    public PokemonResponse getTranslatedPokemon(String name) {
        PokemonSpeciesDto species = pokeApiClient.fetchSpecies(name);
        String standardDescription = extractStandardDescription(species);
        TranslationType translationType = selectTranslationType(species);

        String description = translationClient.translate(translationType, standardDescription)
                .orElse(standardDescription);

        return toResponse(species, description);
    }

    // Rule: cave-dwelling OR legendary Pokemon get the Yoda translation;
    // everything else gets Shakespeare.
    private TranslationType selectTranslationType(PokemonSpeciesDto species) {
        boolean isCaveDweller = species.habitat() != null
                && CAVE_HABITAT.equalsIgnoreCase(species.habitat().name());
        return (isCaveDweller || species.isLegendary()) ? TranslationType.YODA : TranslationType.SHAKESPEARE;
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
