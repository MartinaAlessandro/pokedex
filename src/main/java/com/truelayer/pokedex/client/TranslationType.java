package com.truelayer.pokedex.client;

public enum TranslationType {

    SHAKESPEARE("shakespeare"),
    YODA("yoda");

    private final String path;

    TranslationType(String path) {
        this.path = path;
    }

    public String getPath() {
        return path;
    }
}
