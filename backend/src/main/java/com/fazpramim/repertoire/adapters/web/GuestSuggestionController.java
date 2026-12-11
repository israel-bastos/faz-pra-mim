package com.fazpramim.repertoire.adapters.web;

import com.fazpramim.repertoire.application.GuestSuggestionService;
import com.fazpramim.repertoire.domain.GuestRepertoireSuggestion;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/repertoire-suggestions")
public class GuestSuggestionController {
    private final GuestSuggestionService service;

    public GuestSuggestionController(GuestSuggestionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<GuestRepertoireSuggestion> suggest(@RequestBody @Valid GuestSuggestionRecordDto input) {
        return ResponseEntity.status(HttpStatus.OK).body(service.suggest(input));
    }
}
