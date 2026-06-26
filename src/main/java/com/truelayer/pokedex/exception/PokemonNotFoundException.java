package com.truelayer.pokedex.exception;

public class PokemonNotFoundException extends RuntimeException {

    public PokemonNotFoundException(String pokemonName) {
        super("Pokemon not found: " + pokemonName);
    }
}
