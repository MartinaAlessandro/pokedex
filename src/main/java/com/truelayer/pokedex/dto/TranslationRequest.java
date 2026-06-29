package com.truelayer.pokedex.dto;

/**
 * Request body for FunTranslations' {@code POST /translate/{type}} endpoints,
 * e.g. {"text": "..."}.
 */
public record TranslationRequest(String text) {
}
