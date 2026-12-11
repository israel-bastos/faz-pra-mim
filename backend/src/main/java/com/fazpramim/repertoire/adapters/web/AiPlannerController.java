package com.fazpramim.repertoire.adapters.web;

import com.fazpramim.repertoire.adapters.persistence.AiRepertoireDraftModel;
import com.fazpramim.repertoire.adapters.persistence.SavedRepertoireModel;
import com.fazpramim.repertoire.application.AiPlannerService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/ai-repertoire-drafts")
public class AiPlannerController {
    private final AiPlannerService service;
    public AiPlannerController(AiPlannerService service) { this.service = service; }

    @GetMapping("/current")
    public ResponseEntity<AiRepertoireDraftModel> getDraft(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.getDraft(accountId(jwt)));
    }
    @PutMapping("/current")
    public ResponseEntity<AiRepertoireDraftModel> saveDraft(@AuthenticationPrincipal Jwt jwt, @RequestBody @jakarta.validation.Valid AiPlannerRecordDto input) {
        return ResponseEntity.ok(service.saveDraft(accountId(jwt), input));
    }
    @PostMapping
    public ResponseEntity<AiRepertoireDraftModel> generate(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.generate(accountId(jwt)));
    }
    @PostMapping("/snapshots")
    public ResponseEntity<SavedRepertoireModel> saveSnapshot(@AuthenticationPrincipal Jwt jwt,
            @RequestBody @jakarta.validation.Valid RepertoireTitleRecordDto input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSnapshot(accountId(jwt), input));
    }
    private UUID accountId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
