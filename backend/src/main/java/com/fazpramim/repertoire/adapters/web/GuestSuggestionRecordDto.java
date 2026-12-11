package com.fazpramim.repertoire.adapters.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record GuestSuggestionRecordDto(
        @NotNull @Min(60) @Max(180) Integer durationMinutes,
        @NotNull @Min(1) @Max(3) Integer setCount,
        @Size(max = 120) String genre,
        @Size(max = 4000) String notes,
        @Size(max = 4000) String intention,
        @NotNull @Size(min = 1, max = 300) List<@Valid SongRecordDto> songs) {
    public record SongRecordDto(@NotNull UUID songId,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 200) String artist,
            @Min(1) @Max(7200) Integer durationSeconds) { }
}
