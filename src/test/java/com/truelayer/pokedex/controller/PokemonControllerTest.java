package com.truelayer.pokedex.controller;

import com.truelayer.pokedex.dto.PokemonResponse;
import com.truelayer.pokedex.exception.PokemonNotFoundException;
import com.truelayer.pokedex.service.PokemonService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestClientException;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PokemonController.class)
class PokemonControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PokemonService pokemonService;

    @Test
    void getPokemon_returnsOkWithExpectedFields() throws Exception {
        when(pokemonService.getPokemon("mewtwo"))
                .thenReturn(new PokemonResponse("mewtwo", "A cloned Pokemon.", "rare", true));

        mockMvc.perform(get("/pokemon/mewtwo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("mewtwo"))
                .andExpect(jsonPath("$.description").value("A cloned Pokemon."))
                .andExpect(jsonPath("$.habitat").value("rare"))
                .andExpect(jsonPath("$.isLegendary").value(true));
    }

    @Test
    void getPokemon_returnsNotFoundForUnknownPokemon() throws Exception {
        when(pokemonService.getPokemon(eq("notapokemon")))
                .thenThrow(new PokemonNotFoundException("notapokemon"));

        mockMvc.perform(get("/pokemon/notapokemon"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pokemon not found: notapokemon"));
    }

    @Test
    void getPokemon_returnsBadGatewayWhenUpstreamApiFails() throws Exception {
        when(pokemonService.getPokemon(eq("mewtwo")))
                .thenThrow(new RestClientException("PokeAPI unreachable"));

        mockMvc.perform(get("/pokemon/mewtwo"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void getTranslatedPokemon_returnsOkWithTranslatedDescription() throws Exception {
        when(pokemonService.getTranslatedPokemon("mewtwo"))
                .thenReturn(new PokemonResponse("mewtwo", "Created by a scientist, it was.", "rare", true));

        mockMvc.perform(get("/pokemon/translated/mewtwo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Created by a scientist, it was."));
    }
}
