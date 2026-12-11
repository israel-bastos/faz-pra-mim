package com.fazpramim.library.adapters.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "tb_songs")
public class SongModel implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "song_id", nullable = false)
    private UUID songId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "title", nullable = false, length = 240)
    private String title;

    @Column(name = "artist", nullable = false, length = 240)
    private String artist;

    @Column(name = "author", length = 500)
    private String author;

    @Column(name = "genre", length = 120)
    private String genre;

    @Column(name = "duration_seconds")
    private Integer durationSeconds;

    @Column(name = "musicbrainz_recording_id", nullable = true, length = 36)
    private String musicBrainzRecordingId;

    @JsonIgnore
    @Column(name = "musicbrainz_names_allowed", nullable = false)
    private boolean musicBrainzNamesAllowed;

    @Column(name = "stage")
    private Integer stage;

    public SongModel() { }
    public UUID getSongId() { return songId; }
    public void setSongId(UUID songId) { this.songId = songId; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public Integer getDurationSeconds() { return durationSeconds; }
    public void setDurationSeconds(Integer durationSeconds) { this.durationSeconds = durationSeconds; }
    public String getMusicBrainzRecordingId() { return musicBrainzRecordingId; }
    public void setMusicBrainzRecordingId(String musicBrainzRecordingId) { this.musicBrainzRecordingId = musicBrainzRecordingId; }
    public boolean isMusicBrainzNamesAllowed() { return musicBrainzNamesAllowed; }
    public void setMusicBrainzNamesAllowed(boolean musicBrainzNamesAllowed) { this.musicBrainzNamesAllowed = musicBrainzNamesAllowed; }
    public Integer getStage() { return stage; }
    public void setStage(Integer stage) { this.stage = stage; }
}
