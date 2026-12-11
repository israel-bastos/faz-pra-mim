package com.fazpramim.repertoire.adapters.web;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
public record AiPlannerRecordDto(@NotNull @Min(60) @Max(180) Integer durationMinutes,
        @NotNull @Min(1) @Max(3) Integer setCount, @Size(max=120) String genre,
        @Size(max=4000) String notes, @Size(max=4000) String intention,
        @NotNull @Size(max=300) List<@Valid SongSelectionRecordDto> songs) {
    public record SongSelectionRecordDto(@NotNull UUID songId, @NotNull @Min(0) @Max(4) Integer stage,
            @NotNull @Min(1) @Max(3) Integer setNumber) { }
}
