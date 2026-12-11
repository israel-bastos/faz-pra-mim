package com.fazpramim.library.adapters.web;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.application.SongLibraryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/songs")
public class SongController {
    private final SongLibraryService service;
    public SongController(SongLibraryService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<Page<SongModel>> list(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return ResponseEntity.ok(service.list(accountId(jwt), page, size));
    }

    @PostMapping
    public ResponseEntity<SongModel> create(@AuthenticationPrincipal Jwt jwt, @RequestBody @Valid CreateSongRecordDto input) {
        SongModel song = service.create(accountId(jwt), input.title(), input.artist(), input.author(), input.genre(), input.durationSeconds(), input.stage());
        return ResponseEntity.status(HttpStatus.CREATED).body(song);
    }

    @PutMapping("/{songId}")
    public ResponseEntity<SongModel> update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID songId,
                                             @RequestBody @Valid CreateSongRecordDto input) {
        SongModel song = service.update(accountId(jwt), songId, input.title(), input.artist(), input.author(), input.genre(), input.durationSeconds(), input.stage());
        return ResponseEntity.ok(song);
    }

    @DeleteMapping("/{songId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID songId) {
        service.delete(accountId(jwt), songId);
        return ResponseEntity.ok().build();
    }

    private UUID accountId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
