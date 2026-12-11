package com.fazpramim.library.adapters.web;

import com.fazpramim.library.application.SongLibraryService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/song-imports")
public class SongImportController {
    private final SongLibraryService service;
    public SongImportController(SongLibraryService service) { this.service = service; }

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<Void> importTxt(@AuthenticationPrincipal Jwt jwt, @RequestPart("file") MultipartFile file) throws IOException {
        service.importTxt(UUID.fromString(jwt.getSubject()), file.getOriginalFilename(), file.getBytes());
        return ResponseEntity.ok().build();
    }
}
