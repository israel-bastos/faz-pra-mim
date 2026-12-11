package com.fazpramim.library.application;

import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class PublicMusicBrainzService {
    private final MusicBrainzCatalog catalog;

    public PublicMusicBrainzService(MusicBrainzCatalog catalog) {
        this.catalog = catalog;
    }

    public List<MusicBrainzRecording> search(String title, String artist) {
        if (title == null || title.isBlank() || title.length() > 200
                || artist == null || artist.isBlank() || artist.length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT");
        }
        return catalog.search(title.trim(), artist.trim());
    }

    public MusicBrainzMetadata lookup(String recordingId) {
        try {
            UUID.fromString(recordingId);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "INVALID_ARGUMENT");
        }
        return catalog.lookup(recordingId);
    }
}
