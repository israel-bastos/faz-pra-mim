package com.fazpramim.library.adapters.musicbrainz;

import com.fazpramim.library.application.MusicBrainzCatalog;
import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public final class MusicBrainzRestClient implements MusicBrainzCatalog {
    private final RestClient restClient;
    private final JsonMapper jsonMapper;
    private final String userAgent;
    private final URI baseUri;
    private long lastRequestStartedNanos;

    public MusicBrainzRestClient(RestClient restClient, JsonMapper jsonMapper, String userAgent, URI baseUri) {
        this.restClient = restClient;
        this.jsonMapper = jsonMapper;
        this.userAgent = userAgent;
        this.baseUri = baseUri;
    }

    @Override
    public List<MusicBrainzRecording> search(String title, String artist) {
        String query = "recording:\"" + escapeQuery(title) + "\" AND artist:\"" + escapeQuery(artist) + "\"";
        URI uri = UriComponentsBuilder.fromUri(baseUri).path("/recording")
                .queryParam("query", query).queryParam("fmt", "json").queryParam("limit", 5)
                .build().encode().toUri();
        JsonNode response = get(uri);
        List<MusicBrainzRecording> results = new ArrayList<>();
        for (JsonNode recording : response.path("recordings")) {
            String id = text(recording, "id");
            String titleValue = text(recording, "title");
            if (id == null || titleValue == null) continue;
            results.add(new MusicBrainzRecording(id, titleValue, artistCredit(recording.path("artist-credit")),
                    durationSeconds(recording.path("length")), recording.path("score").asInt(0)));
        }
        return List.copyOf(results);
    }

    @Override
    public MusicBrainzMetadata lookup(String recordingId) {
        URI uri = UriComponentsBuilder.fromUri(baseUri).path("/recording/{id}")
                .queryParam("inc", "artist-credits+genres+work-rels").queryParam("fmt", "json")
                .buildAndExpand(recordingId).encode().toUri();
        JsonNode recording = get(uri);
        return new MusicBrainzMetadata(text(recording, "title"), authors(recording.path("relations")),
                genres(recording.path("genres")), durationSeconds(recording.path("length")));
    }

    private synchronized JsonNode get(URI uri) {
        for (int attempt = 0; attempt < 3; attempt++) {
            waitForRateLimit();
            lastRequestStartedNanos = System.nanoTime();
            try {
                String body = restClient.get().uri(uri).header("User-Agent", userAgent).retrieve().body(String.class);
                return body == null ? jsonMapper.createObjectNode() : jsonMapper.readTree(body);
            } catch (RestClientResponseException exception) {
                if (exception.getStatusCode().value() != HttpStatus.SERVICE_UNAVAILABLE.value() || attempt == 2) {
                    throw unavailable();
                }
            } catch (RestClientException exception) {
                throw unavailable();
            }
        }
        throw unavailable();
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MUSICBRAINZ_UNAVAILABLE");
    }

    private void waitForRateLimit() {
        if (lastRequestStartedNanos == 0) return;
        long minimumInterval = 1_200_000_000L;
        long remaining = minimumInterval - (System.nanoTime() - lastRequestStartedNanos);
        if (remaining <= 0) return;
        try {
            long millis = remaining / 1_000_000L;
            int nanos = (int) (remaining % 1_000_000L);
            Thread.sleep(millis, nanos);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "MUSICBRAINZ_UNAVAILABLE");
        }
    }

    private String escapeQuery(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private String artistCredit(JsonNode credits) {
        StringBuilder value = new StringBuilder();
        for (JsonNode credit : credits) {
            String name = text(credit, "name");
            if (name == null) name = text(credit.path("artist"), "name");
            if (name != null) value.append(name);
            String joinPhrase = text(credit, "joinphrase");
            if (joinPhrase != null) value.append(joinPhrase);
        }
        return value.isEmpty() ? "" : value.toString().strip();
    }

    private String authors(JsonNode relations) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (JsonNode relation : relations) {
            String type = text(relation, "type");
            if (type == null) continue;
            String normalized = type.toLowerCase(Locale.ROOT);
            if (normalized.contains("composer") || normalized.contains("lyricist") || normalized.contains("writer")) {
                String name = text(relation.path("artist"), "name");
                if (name != null) names.add(name);
            }
        }
        return names.isEmpty() ? null : String.join(", ", names);
    }

    private String genres(JsonNode values) {
        List<String> names = new ArrayList<>();
        for (JsonNode value : values) {
            String name = text(value, "name");
            if (name != null && !names.contains(name)) names.add(name);
        }
        String result = String.join(", ", names);
        return result.length() > 120 ? result.substring(0, 120) : result.isBlank() ? null : result;
    }

    private Integer durationSeconds(JsonNode length) {
        if (!length.isNumber() || length.asLong() <= 0) return null;
        return (int) Math.round(length.asLong() / 1000.0);
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asString().isBlank() ? null : value.asString();
    }
}
