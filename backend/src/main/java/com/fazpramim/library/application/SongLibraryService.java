package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.adapters.persistence.SongRepository;
import com.fazpramim.library.domain.Song;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class SongLibraryService {
    private final SongRepository songs;
    private final TxtSongImportParser importParser;

    public SongLibraryService(SongRepository songs, TxtSongImportParser importParser) {
        this.songs = songs;
        this.importParser = importParser;
    }

    @Transactional(readOnly = true)
    public Page<SongModel> list(UUID accountId, int page, int size) {
        return songs.findAllByAccountId(accountId, PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("title"), Sort.Order.asc("artist"), Sort.Order.asc("songId"))));
    }

    @Transactional
    public SongModel create(UUID accountId, String title, String artist, String author, String genre, Integer durationSeconds) {
        return create(accountId, title, artist, author, genre, durationSeconds, null);
    }

    @Transactional
    public SongModel create(UUID accountId, String title, String artist, String author, String genre, Integer durationSeconds, Integer stage) {
        validateStage(stage);
        if (songs.existsByNormalizedTitle(accountId, importParser.normalizeTitle(title))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "DUPLICATE_SONG_TITLE");
        }
        Song domainSong = Song.register(UUID.randomUUID(), accountId, title, artist, author, genre, durationSeconds);
        SongModel model = toModel(domainSong);
        model.setStage(stage);
        return songs.save(model);
    }

    @Transactional
    public SongModel update(UUID accountId, UUID songId, String title, String artist, String author, String genre, Integer durationSeconds) {
        return update(accountId, songId, title, artist, author, genre, durationSeconds, null);
    }

    @Transactional
    public SongModel update(UUID accountId, UUID songId, String title, String artist, String author, String genre, Integer durationSeconds, Integer stage) {
        validateStage(stage);
        SongModel song = songs.findBySongIdAndAccountId(songId, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (songs.existsByNormalizedTitle(accountId, importParser.normalizeTitle(title)) &&
                !importParser.normalizeTitle(song.getTitle()).equals(importParser.normalizeTitle(title))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "DUPLICATE_SONG_TITLE");
        }
        Song domainSong = Song.register(songId, accountId, song.getTitle(), song.getArtist(), song.getAuthor(),
                song.getGenre(), song.getDurationSeconds());
        domainSong.correctInformation(title, artist, author, genre, durationSeconds);
        if (!song.getTitle().equals(title.strip()) || !song.getArtist().equals(artist.strip())) {
            song.setMusicBrainzRecordingId(null);
            song.setMusicBrainzNamesAllowed(false);
        }
        setSongValues(song, domainSong);
        song.setStage(stage);
        return songs.save(song);
    }

    @Transactional
    public void delete(UUID accountId, UUID songId) {
        SongModel song = songs.findBySongIdAndAccountId(songId, accountId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        songs.delete(song);
    }

    @Transactional
    public void importTxt(UUID accountId, String fileName, byte[] content) {
        if (fileName == null || !fileName.toLowerCase(java.util.Locale.ROOT).endsWith(".txt")) {
            throw new TxtSongImportException("INVALID_IMPORT_FORMAT", java.util.List.of());
        }
        String text = new String(content, StandardCharsets.UTF_8);
        for (ImportedSong imported : importParser.parse(text)) {
            String normalized = importParser.normalizeTitle(imported.title());
            if (!songs.existsByNormalizedTitle(accountId, normalized)) {
                Song domainSong = Song.register(UUID.randomUUID(), accountId, imported.title(), imported.artist(), null, null, null);
                SongModel model = toModel(domainSong);
                model.setMusicBrainzNamesAllowed(true);
                songs.save(model);
            }
        }
    }

    private SongModel toModel(Song domainSong) {
        SongModel model = new SongModel();
        model.setAccountId(domainSong.getAccountId());
        setSongValues(model, domainSong);
        return model;
    }

    private void setSongValues(SongModel model, Song domainSong) {
        model.setTitle(domainSong.getTitle().strip());
        model.setArtist(domainSong.getArtist().strip());
        model.setAuthor(domainSong.getAuthor() == null ? null : domainSong.getAuthor().strip());
        model.setGenre(domainSong.getGenre() == null ? null : domainSong.getGenre().strip());
        model.setDurationSeconds(domainSong.getDurationSeconds());
    }

    private void validateStage(Integer stage) {
        if (stage != null && (stage < 0 || stage > 4)) throw new IllegalArgumentException("INVALID_SONG_STAGE");
    }
}
