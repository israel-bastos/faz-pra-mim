package com.fazpramim.library.adapters.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

public record CreateSongRecordDto(
        @NotBlank @Size(max = 240) String title,
        @NotBlank @Size(max = 240) String artist,
        @Size(max = 500) String author,
        @Size(max = 120) String genre,
        @Positive Integer durationSeconds,
        @Min(0) @Max(4) Integer stage
) { }
