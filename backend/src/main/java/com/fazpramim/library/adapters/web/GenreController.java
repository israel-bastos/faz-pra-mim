package com.fazpramim.library.adapters.web;

import com.fazpramim.library.adapters.persistence.GenreModel;
import com.fazpramim.library.application.GenreCatalogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/genres")
public class GenreController {
    private final GenreCatalogService service;

    public GenreController(GenreCatalogService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<GenreModel>> list() {
        return ResponseEntity.ok(service.list());
    }
}
