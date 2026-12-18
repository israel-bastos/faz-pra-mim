package com.fazpramim.repertoire.application;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import com.fazpramim.repertoire.adapters.web.GuestSuggestionRecordDto;
import com.fazpramim.repertoire.domain.GuestRepertoireSuggestion;
import com.fazpramim.repertoire.domain.SetConfiguration;
import com.fazpramim.repertoire.domain.SetConfigurationPolicy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class GuestSuggestionService {
    private final SuggestionProvider suggestionProvider;
    private final GuestSuggestionQuota quota;
    private final boolean guestEnabled;
    private final int dailyLimit;
    private final int maxPromptBytes;
    private final int maxOutputTokens;
    private final JsonMapper mapper = new JsonMapper();

    public GuestSuggestionService(SuggestionProvider suggestionProvider, GuestSuggestionQuota quota,
            @Value("${integrations.repertoire.guest.enabled:false}") boolean guestEnabled,
            @Value("${integrations.repertoire.guest.daily-limit:0}") int dailyLimit,
            @Value("${integrations.repertoire.guest.max-prompt-bytes:0}") int maxPromptBytes,
            @Value("${integrations.repertoire.guest.max-output-tokens:0}") int maxOutputTokens) {
        this.suggestionProvider = suggestionProvider;
        this.quota = quota;
        this.guestEnabled = guestEnabled;
        this.dailyLimit = dailyLimit;
        this.maxPromptBytes = maxPromptBytes;
        this.maxOutputTokens = maxOutputTokens;
    }

    public GuestRepertoireSuggestion suggest(GuestSuggestionRecordDto input, UUID visitor) {
        validateInput(input);
        List<SetConfiguration> setConfigurations = input.sets().stream()
                .map(set -> new SetConfiguration(set.setNumber(), set.durationMinutes(), set.targetSongCount())).toList();
        SetConfigurationPolicy.validate(setConfigurations);
        if (!SetConfigurationPolicy.hasLibraryCapacity(setConfigurations,
                input.songs().stream().map(GuestSuggestionRecordDto.SongRecordDto::durationSeconds).toList())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "LIBRARY_DURATION_INSUFFICIENT");
        }
        if (!guestEnabled || dailyLimit <= 0 || maxPromptBytes <= 0 || maxOutputTokens <= 0
                || !suggestionProvider.isAvailable()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI_NOT_CONFIGURED");
        }
        try {
            String prompt = createPrompt(input);
            if (prompt.getBytes(StandardCharsets.UTF_8).length > maxPromptBytes) {
                throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, "AI_REQUEST_TOO_LARGE");
            }
            quota.reserve(visitor, dailyLimit);
            JsonNode root = mapper.readTree(stripFences(requestSuggestion(prompt)));
            JsonNode items = root.path("songs");
            if (!items.isArray()) throw invalidSuggestion();
            List<GuestRepertoireSuggestion.SongSelection> selections = new java.util.ArrayList<>();
            for (JsonNode item : items) {
                selections.add(new GuestRepertoireSuggestion.SongSelection(
                        UUID.fromString(item.path("songId").asText()), item.path("stage").asInt(-1),
                        item.path("setNumber").asInt(-1)));
            }
            validateSuggestion(input, selections, setConfigurations);
            return new GuestRepertoireSuggestion(List.copyOf(selections));
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI_SUGGESTION_FAILED", exception);
        }
    }

    private String requestSuggestion(String prompt) {
        try {
            return suggestionProvider.suggestGuest(prompt, maxOutputTokens);
        } catch (RuntimeException exception) {
            Throwable cause = exception;
            while (cause != null) {
                if (cause instanceof java.io.IOException || cause instanceof org.springframework.web.client.ResourceAccessException) {
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI_CONNECTION_FAILED", exception);
                }
                cause = cause.getCause();
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI_PROVIDER_UNAVAILABLE", exception);
        }
    }

    private void validateInput(GuestSuggestionRecordDto input) {
        if (input == null || input.sets() == null || input.sets().isEmpty() || input.sets().size() > 3
                || input.songs() == null || input.songs().isEmpty() || input.songs().size() > 300) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_FAILED");
        }
        try {
            SetConfigurationPolicy.validate(input.sets().stream()
                    .map(set -> set == null ? null : new SetConfiguration(set.setNumber(), set.durationMinutes(), set.targetSongCount())).toList());
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_FAILED");
        }
        Set<UUID> ids = new HashSet<>();
        for (GuestSuggestionRecordDto.SongRecordDto song : input.songs()) {
            if (song == null || song.songId() == null || song.title() == null || song.title().isBlank()
                    || song.title().length() > 200 || song.artist() == null || song.artist().isBlank()
                    || song.artist().length() > 200 || song.durationSeconds() != null
                    && (song.durationSeconds() < 1 || song.durationSeconds() > 7200)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_FAILED");
            }
            if (!ids.add(song.songId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "REQUEST_VALIDATION_FAILED");
            }
        }
    }

    private void validateSuggestion(GuestSuggestionRecordDto input,
            List<GuestRepertoireSuggestion.SongSelection> selections, List<SetConfiguration> sets) {
        Map<UUID, GuestSuggestionRecordDto.SongRecordDto> library = new LinkedHashMap<>();
        input.songs().forEach(song -> library.put(song.songId(), song));
        Set<UUID> selected = new HashSet<>();
        Set<Integer> populatedSets = new HashSet<>();
        Map<Integer, List<Integer>> durationsBySet = new java.util.HashMap<>();
        int previousSet = 0;
        int previousStageRank = -1;
        for (GuestRepertoireSuggestion.SongSelection selection : selections) {
            if (!selected.add(selection.songId()) || !library.containsKey(selection.songId())
                    || !isStageValid(selection.stage(), selection.setNumber(), input.sets().size())
                    || selection.setNumber() < previousSet) throw invalidSuggestion();
            if (selection.setNumber() != previousSet) previousStageRank = -1;
            int currentStageRank = stageRank(selection.stage(), selection.setNumber(), input.sets().size());
            if (currentStageRank < previousStageRank) throw invalidSuggestion();
            populatedSets.add(selection.setNumber());
            durationsBySet.computeIfAbsent(selection.setNumber(), ignored -> new java.util.ArrayList<>())
                    .add(library.get(selection.songId()).durationSeconds());
            previousSet = selection.setNumber();
            previousStageRank = currentStageRank;
        }
        if (selected.isEmpty() || populatedSets.size() != input.sets().size()) throw invalidSuggestion();
        if (!SetConfigurationPolicy.exceedsEachSet(sets, durationsBySet)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI_SUGGESTION_DURATION_INSUFFICIENT");
        }
    }

    private String createPrompt(GuestSuggestionRecordDto input) throws Exception {
        List<Map<String, Object>> songs = input.songs().stream().map(song -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("songId", song.songId()); item.put("title", song.title());
            item.put("artist", song.artist()); item.put("durationSeconds", song.durationSeconds());
            return item;
        }).toList();
        return "Monte um roteiro de show usando somente as músicas enviadas. Retorne somente JSON válido no formato "
                + "{\"songs\":[{\"songId\":\"UUID\",\"stage\":0,\"setNumber\":1}]}. "
                + "A duração em minutos é uma meta mínima do tempo tocado; use somente durações conhecidas e não invente dados. "
                + "Cada música pode aparecer uma vez. stage: 0 Início, 1 Meio, 2 Pré-intervalo, 3 Pós-intervalo, 4 Final. "
                + "Sets em ordem crescente; um set usa Início, Meio, Final; primeiro set usa Início, Meio, Pré-intervalo; "
                + "sets seguintes usam Pós-intervalo, Meio, Pré-intervalo, e o último pode terminar em Final. "
                + "Configuração por set=" + mapper.writeValueAsString(input.sets())
                + ", gênero/estilo=" + Objects.toString(input.genre(), "não informado")
                + ", notas=" + Objects.toString(input.notes(), "não informadas")
                + ", intenção=" + Objects.toString(input.intention(), "não informada")
                + ". Regra vinculante: siga cada configuração por set; duração tem prioridade sobre quantidade-alvo; exceda a duração do set sem encurtar. "
                + "A duração total é somente a soma estimada dos sets. Dados da biblioteca: " + mapper.writeValueAsString(songs);
    }

    private boolean isStageValid(int stage, int set, int count) {
        if (stage < 0 || stage > 4 || set < 1 || set > count) return false;
        if (count == 1) return stage == 0 || stage == 1 || stage == 4;
        if (set == 1) return stage == 0 || stage == 1 || stage == 2;
        if (set == count) return stage == 1 || stage == 3 || stage == 4;
        return stage == 1 || stage == 2 || stage == 3;
    }

    private int stageRank(int stage, int set, int count) {
        if (stage == 1) return 1;
        if (count == 1) return stage == 0 ? 0 : 2;
        if (set == 1) return stage == 0 ? 0 : 2;
        return stage == 3 ? 0 : 2;
    }

    private ResponseStatusException invalidSuggestion() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI_SUGGESTION_FAILED");
    }

    private String stripFences(String response) {
        String cleaned = response.trim();
        return cleaned.startsWith("```") ? cleaned.replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "") : cleaned;
    }
}
