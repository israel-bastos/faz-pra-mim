package com.fazpramim.repertoire.domain;

import java.util.List;
import java.util.UUID;

public record GuestRepertoireSuggestion(List<SongSelection> songs) {
    public record SongSelection(UUID songId, int stage, int setNumber) { }
}
