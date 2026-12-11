package com.fazpramim.library.adapters.web;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.application.SongMetadataService;
import com.fazpramim.library.domain.MusicBrainzRecording;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/songs/{songId}/musicbrainz-matches")
public class SongMetadataController {
    private final SongMetadataService service;

    public SongMetadataController(SongMetadataService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<MusicBrainzRecording>> search(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID songId) {
        return ResponseEntity.ok(service.search(accountId(jwt), songId));
    }

    @PostMapping
    public ResponseEntity<SongModel> select(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID songId,
            @RequestBody @Valid SelectMusicBrainzRecordingRecordDto input) {
        return ResponseEntity.status(HttpStatus.OK).body(service.apply(accountId(jwt), songId, input.recordingId()));
    }

    @PostMapping("/automatic-match")
    public ResponseEntity<SongModel> matchAutomatically(@AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID songId) {
        var match = service.autoLinkFirstExactMatch(accountId(jwt), songId);
        if (match.isPresent()) return ResponseEntity.ok(match.get());
        return ResponseEntity.noContent().build();
    }

    private UUID accountId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
