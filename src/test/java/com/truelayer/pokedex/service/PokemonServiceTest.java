package com.truelayer.pokedex.service;

import com.truelayer.pokedex.client.PokeApiClient;
import com.truelayer.pokedex.client.TranslationClient;
import com.truelayer.pokedex.client.TranslationType;
import com.truelayer.pokedex.dto.PokemonResponse;
import com.truelayer.pokedex.dto.PokemonSpeciesDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PokemonServiceTest {

    private PokeApiClient pokeApiClient;
    private TranslationClient translationClient;
    private PokemonService pokemonService;

    @BeforeEach
    void setUp() {
        pokeApiClient = mock(PokeApiClient.class);
        translationClient = mock(TranslationClient.class);
        pokemonService = new PokemonService(pokeApiClient, translationClient);
    }

    @Test
    void getPokemon_returnsStandardDescriptionAndMetadata() {
        when(pokeApiClient.fetchSpecies("mewtwo")).thenReturn(legendarySpecies("mewtwo", "rare"));

        PokemonResponse response = pokemonService.getPokemon("mewtwo");

        assertThat(response.name()).isEqualTo("mewtwo");
        assertThat(response.description())
                .isEqualTo("It was created by a scientist after years of horrific gene splicing and DNA engineering experiments.");
        assertThat(response.habitat()).isEqualTo("rare");
        assertThat(response.isLegendary()).isTrue();
        verifyNoInteractions(translationClient);
    }

    @Test
    void getPokemon_cleansNewlinesAndFormFeedsFromFlavorText() {
        PokemonSpeciesDto species = speciesWithFlavorText("It was created\nby a scientist\fafter years.", "rare", true);
        when(pokeApiClient.fetchSpecies("mewtwo")).thenReturn(species);

        PokemonResponse response = pokemonService.getPokemon("mewtwo");

        assertThat(response.description()).isEqualTo("It was created by a scientist after years.");
    }

    @Test
    void getPokemon_returnsNullHabitatWhenPokemonHasNone() {
        PokemonSpeciesDto species = new PokemonSpeciesDto("ditto", null, false,
                List.of(new PokemonSpeciesDto.FlavorTextEntry(
                        "Capable of copying an enemy's genetic code.",
                        new PokemonSpeciesDto.Language("en"))));
        when(pokeApiClient.fetchSpecies("ditto")).thenReturn(species);

        PokemonResponse response = pokemonService.getPokemon("ditto");

        assertThat(response.habitat()).isNull();
    }

    @Test
    void getTranslatedPokemon_usesYodaForLegendaryPokemon() {
        when(pokeApiClient.fetchSpecies("mewtwo")).thenReturn(legendarySpecies("mewtwo", "rare"));
        when(translationClient.translate(eq(TranslationType.YODA), any()))
                .thenReturn(Optional.of("Created by a scientist, it was."));

        PokemonResponse response = pokemonService.getTranslatedPokemon("mewtwo");

        assertThat(response.description()).isEqualTo("Created by a scientist, it was.");
        verify(translationClient).translate(eq(TranslationType.YODA), any());
        verify(translationClient, never()).translate(eq(TranslationType.SHAKESPEARE), any());
    }

    @Test
    void getTranslatedPokemon_usesYodaForCaveHabitatEvenWhenNotLegendary() {
        PokemonSpeciesDto zubat = speciesWithFlavorText("Forms colonies in perpetually dark places.", "cave", false);
        when(pokeApiClient.fetchSpecies("zubat")).thenReturn(zubat);
        when(translationClient.translate(eq(TranslationType.YODA), any()))
                .thenReturn(Optional.of("In perpetually dark places, colonies it forms."));

        PokemonResponse response = pokemonService.getTranslatedPokemon("zubat");

        assertThat(response.description()).isEqualTo("In perpetually dark places, colonies it forms.");
    }

    @Test
    void getTranslatedPokemon_usesShakespeareForOrdinaryNonCavePokemon() {
        PokemonSpeciesDto pikachu = speciesWithFlavorText(
                "When several of these Pokemon gather, their electricity could build and cause lightning storms.",
                "forest", false);
        when(pokeApiClient.fetchSpecies("pikachu")).thenReturn(pikachu);
        when(translationClient.translate(eq(TranslationType.SHAKESPEARE), any()))
                .thenReturn(Optional.of("Shakespearean pikachu description"));

        PokemonResponse response = pokemonService.getTranslatedPokemon("pikachu");

        assertThat(response.description()).isEqualTo("Shakespearean pikachu description");
        verify(translationClient).translate(eq(TranslationType.SHAKESPEARE), any());
    }

    @Test
    void getTranslatedPokemon_fallsBackToStandardDescriptionWhenTranslationUnavailable() {
        PokemonSpeciesDto pikachu = speciesWithFlavorText("Standard pikachu description.", "forest", false);
        when(pokeApiClient.fetchSpecies("pikachu")).thenReturn(pikachu);
        when(translationClient.translate(eq(TranslationType.SHAKESPEARE), any()))
                .thenReturn(Optional.empty());

        PokemonResponse response = pokemonService.getTranslatedPokemon("pikachu");

        assertThat(response.description()).isEqualTo("Standard pikachu description.");
    }

    private PokemonSpeciesDto legendarySpecies(String name, String habitat) {
        return new PokemonSpeciesDto(name, new PokemonSpeciesDto.Habitat(habitat), true,
                List.of(new PokemonSpeciesDto.FlavorTextEntry(
                        "It was created by a scientist after years of horrific gene splicing and DNA engineering experiments.",
                        new PokemonSpeciesDto.Language("en"))));
    }

    private PokemonSpeciesDto speciesWithFlavorText(String flavorText, String habitat, boolean legendary) {
        return new PokemonSpeciesDto("species", new PokemonSpeciesDto.Habitat(habitat), legendary,
                List.of(new PokemonSpeciesDto.FlavorTextEntry(flavorText, new PokemonSpeciesDto.Language("en"))));
    }
}
