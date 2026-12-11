package com.fazpramim.library.domain;

import java.util.Arrays;

public enum MusicGenre {
    ROCK("Rock"), POP_ROCK("Pop Rock"), PAGODE("Pagode"), SERTANEJO("Sertanejo"), MPB("MPB"), SAMBA("Samba");
    private final String name;
    MusicGenre(String name) { this.name = name; }
    public String getName() { return name; }
    public static boolean supports(String name) {
        return Arrays.stream(values()).anyMatch(genre -> genre.name.equals(name));
    }
}
