package com.fazpramim.repertoire.adapters.web;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
public record AiPlannerRecordDto(@NotNull @Size(min = 1, max = 3) List<@Valid SetConfigurationRecordDto> sets, @Size(max=120) String genre,
        @Size(max=4000) String notes, @Size(max=4000) String intention,
        @NotNull @Size(max=300) List<@Valid SongSelectionRecordDto> songs) {
    public AiPlannerRecordDto(Integer durationMinutes, Integer setCount, String genre, String notes, String intention,
            List<SongSelectionRecordDto> songs) {
        this(legacySets(durationMinutes, setCount), genre, notes, intention, songs);
    }
    private static List<SetConfigurationRecordDto> legacySets(Integer duration, Integer count) {
        int safeCount = count == null ? 1 : count;
        int base = duration == null ? 60 : duration / safeCount;
        int remainder = duration == null ? 0 : duration % safeCount;
        return java.util.stream.IntStream.rangeClosed(1, safeCount)
                .mapToObj(number -> new SetConfigurationRecordDto(number, base + (number <= remainder ? 1 : 0), 15)).toList();
    }
    public record SetConfigurationRecordDto(@NotNull @Min(1) @jakarta.validation.constraints.Max(3) Integer setNumber,
            @NotNull @Min(1) @jakarta.validation.constraints.Max(120) Integer durationMinutes,
            @NotNull @Min(1) Integer targetSongCount) { }
    public record SongSelectionRecordDto(@NotNull UUID songId, @NotNull @Min(0) @Max(4) Integer stage,
            @NotNull @Min(1) @Max(3) Integer setNumber) { }
}
