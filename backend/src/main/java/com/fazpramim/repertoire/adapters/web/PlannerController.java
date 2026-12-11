package com.fazpramim.repertoire.adapters.web;

import com.fazpramim.repertoire.adapters.persistence.RepertoireDraftModel;
import com.fazpramim.repertoire.adapters.persistence.RepertoireSnapshotModel;
import com.fazpramim.repertoire.adapters.persistence.SavedRepertoireModel;
import com.fazpramim.repertoire.application.PlannerService;
import com.fazpramim.repertoire.application.SavedRepertoireService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/repertoires")
public class PlannerController {
    private final PlannerService service;
    private final SavedRepertoireService savedRepertoires;
    public PlannerController(PlannerService service, SavedRepertoireService savedRepertoires) { this.service = service; this.savedRepertoires = savedRepertoires; }

    @GetMapping("/current")
    public ResponseEntity<RepertoireDraftModel> getDraft(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(service.getDraft(accountId(jwt)));
    }

    @PutMapping("/current")
    public ResponseEntity<RepertoireDraftModel> saveDraft(@AuthenticationPrincipal Jwt jwt,
            @RequestBody @jakarta.validation.Valid PlannerRecordDto input) {
        return ResponseEntity.ok(service.saveDraft(accountId(jwt), input));
    }

    @PostMapping
    public ResponseEntity<SavedRepertoireModel> createSnapshot(@AuthenticationPrincipal Jwt jwt,
            @RequestBody @jakarta.validation.Valid RepertoireTitleRecordDto input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createSnapshot(accountId(jwt), input));
    }

    @GetMapping
    public ResponseEntity<List<SavedRepertoireModel>> listSnapshots(@AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok(savedRepertoires.list(accountId(jwt)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SavedRepertoireModel> get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ResponseEntity.ok(savedRepertoires.get(accountId(jwt), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SavedRepertoireModel> update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
            @RequestBody @jakarta.validation.Valid RepertoireUpdateRecordDto input) {
        return ResponseEntity.ok(savedRepertoires.update(accountId(jwt), id, input));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        savedRepertoires.delete(accountId(jwt), id);
        return ResponseEntity.ok().build();
    }

    private UUID accountId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }
}
