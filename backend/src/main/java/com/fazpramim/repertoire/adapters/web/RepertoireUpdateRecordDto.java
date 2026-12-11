package com.fazpramim.repertoire.adapters.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record RepertoireUpdateRecordDto(String title,
        @NotNull @Size(max = 300) List<@Valid SongRecordDto> songs) {
    public record SongRecordDto(@NotNull UUID songId, @NotNull Integer setNumber) { }
}
