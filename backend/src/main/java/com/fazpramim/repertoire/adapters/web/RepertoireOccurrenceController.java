package com.fazpramim.repertoire.adapters.web;

import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotModel;
import com.fazpramim.repertoire.application.SavedRepertoireService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repertoire-occurrences")
public class RepertoireOccurrenceController {
    private final SavedRepertoireService service;
    public RepertoireOccurrenceController(SavedRepertoireService service) { this.service = service; }
    @GetMapping
    public ResponseEntity<List<RepertoireSnapshotModel>> list(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.occurrences(UUID.fromString(jwt.getSubject())));
    }
}
