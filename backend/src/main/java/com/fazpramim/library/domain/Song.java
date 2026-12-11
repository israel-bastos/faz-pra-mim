package com.fazpramim.library.domain;

import java.util.UUID;
import com.fazpramim.common.domain.DomainErrorCode;
import com.fazpramim.common.domain.DomainValidationException;

public final class Song {

    private final UUID songId;
    private final UUID accountId;
    private String title;
    private String artist;
    private String author;
    private String genre;
    private Integer durationSeconds;

    private Song(UUID songId, UUID accountId, String title, String artist, String author, String genre, Integer durationSeconds) {
        this.songId = requireValue(songId, DomainErrorCode.SONG_ID_REQUIRED);
        this.accountId = requireValue(accountId, DomainErrorCode.SONG_ACCOUNT_ID_REQUIRED);
        validateInformation(title, artist);
        this.title = title;
        this.artist = artist;
        this.author = author;
        this.genre = genre;
        this.durationSeconds = durationSeconds;
    }

    public static Song register(UUID songId, UUID accountId, String title, String artist,
                                String author, String genre, Integer durationSeconds) {
        return new Song(songId, accountId, title, artist, author, genre, durationSeconds);
    }

    public void correctInformation(String title, String artist, String author, String genre, Integer durationSeconds) {
        validateInformation(title, artist);
        this.title = title;
        this.artist = artist;
        this.author = author;
        this.genre = genre;
        this.durationSeconds = durationSeconds;
    }

    public UUID getSongId() {
        return songId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getTitle() {
        return title;
    }

    public String getArtist() {
        return artist;
    }

    public String getAuthor() {
        return author;
    }

    public String getGenre() {
        return genre;
    }

    public Integer getDurationSeconds() {
        return durationSeconds;
    }

    private static void validateInformation(String title, String artist) {
        requireText(title, DomainErrorCode.SONG_TITLE_REQUIRED);
        requireText(artist, DomainErrorCode.SONG_ARTIST_REQUIRED);
    }

    private static void requireText(String value, DomainErrorCode errorCode) {
        if (value == null || value.isBlank()) {
            throw new DomainValidationException(errorCode);
        }
    }

    private static <T> T requireValue(T value, DomainErrorCode errorCode) {
        if (value == null) {
            throw new DomainValidationException(errorCode);
        }
        return value;
    }
}
