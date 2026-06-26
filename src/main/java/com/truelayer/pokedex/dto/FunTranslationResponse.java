package com.truelayer.pokedex.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record FunTranslationResponse(Contents contents) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Contents(String translated) {
    }
}
