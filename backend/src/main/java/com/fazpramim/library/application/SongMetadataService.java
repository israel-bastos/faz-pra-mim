package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.adapters.persistence.SongRepository;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class SongMetadataService {
    private final SongRepository songs;
    private final MusicBrainzCatalog catalog;

    public SongMetadataService(SongRepository songs, MusicBrainzCatalog catalog) {
        this.songs = songs;
        this.catalog = catalog;
    }

    public List<MusicBrainzRecording> search(UUID accountId, UUID songId) {
        SongModel song = findSong(accountId, songId);
        return catalog.search(song.getTitle(), song.getArtist());
    }

    public SongModel apply(UUID accountId, UUID songId, String recordingId) {
        SongModel song = findSong(accountId, songId);
        return apply(song, recordingId, null);
    }

    public Optional<SongModel> autoLinkFirstExactMatch(UUID accountId, UUID songId) {
        SongModel song = findSong(accountId, songId);
        return catalog.search(song.getTitle(), song.getArtist()).stream()
                .filter(recording -> normalize(recording.title()).equals(normalize(song.getTitle()))
                        && normalize(recording.artist()).equals(normalize(song.getArtist())))
                .findFirst()
                .map(recording -> apply(song, recording.recordingId(), recording));
    }

    private SongModel apply(SongModel song, String recordingId, MusicBrainzRecording recording) {
        var metadata = catalog.lookup(recordingId);
        if (recording != null && song.isMusicBrainzNamesAllowed()) {
            song.setTitle(recording.title());
            song.setArtist(recording.artist());
        }
        if (isBlank(song.getAuthor())) song.setAuthor(metadata.author());
        if (isBlank(song.getGenre())) song.setGenre(metadata.genre());
        if (song.getDurationSeconds() == null) {
            song.setDurationSeconds(metadata.durationSeconds() != null ? metadata.durationSeconds()
                    : recording == null ? null : recording.durationSeconds());
        }
        song.setMusicBrainzRecordingId(recordingId);
        return songs.save(song);
    }

    private String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private SongModel findSong(UUID accountId, UUID songId) {
        return songs.findBySongIdAndAccountId(songId, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
