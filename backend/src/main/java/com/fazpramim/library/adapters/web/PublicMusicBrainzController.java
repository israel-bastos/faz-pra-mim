package com.fazpramim.library.adapters.web;

import com.fazpramim.library.application.PublicMusicBrainzService;
import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/musicbrainz-recordings")
public class PublicMusicBrainzController {
    private final PublicMusicBrainzService service;

    public PublicMusicBrainzController(PublicMusicBrainzService service) {
        this.service = service;
    }

    @GetMapping
    public ResponseEntity<List<MusicBrainzRecording>> search(@RequestParam String title,
            @RequestParam String artist) {
        return ResponseEntity.status(HttpStatus.OK).body(service.search(title, artist));
    }

    @GetMapping("/{recordingId}")
    public ResponseEntity<MusicBrainzMetadata> lookup(@PathVariable String recordingId) {
        return ResponseEntity.status(HttpStatus.OK).body(service.lookup(recordingId));
    }
}
