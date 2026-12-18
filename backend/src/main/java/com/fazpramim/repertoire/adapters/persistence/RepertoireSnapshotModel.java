package com.fazpramim.repertoire.adapters.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tb_repertoire_occurrences")
public class RepertoireSnapshotModel implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "occurrence_id", nullable = false)
    private UUID snapshotId;
    @Column(name = "account_id", nullable = false)
    private UUID accountId;
    @Column(name = "title", nullable = false, length = 100)
    private String title;
    @Column(name = "source_repertoire_id")
    private UUID sourceRepertoireId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_repertoire_occurrence_sets", joinColumns = @JoinColumn(name = "occurrence_id", nullable = false))
    @OrderColumn(name = "position")
    private List<SetConfigurationModel> sets = new ArrayList<>();
    @Column(name = "show_genre", length = 120)
    private String genre;
    @Column(name = "notes", columnDefinition = "text")
    private String notes;
    @Column(name = "intention", columnDefinition = "text")
    private String intention;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_repertoire_occurrence_songs", joinColumns = @JoinColumn(name = "occurrence_id", nullable = false))
    @OrderColumn(name = "position")
    private List<SongSnapshot> songs = new ArrayList<>();

    public RepertoireSnapshotModel() { }
    public UUID getSnapshotId() { return snapshotId; }
    public void setSnapshotId(UUID snapshotId) { this.snapshotId = snapshotId; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public UUID getSourceRepertoireId() { return sourceRepertoireId; }
    public void setSourceRepertoireId(UUID sourceRepertoireId) { this.sourceRepertoireId = sourceRepertoireId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public List<SetConfigurationModel> getSets() { return sets; }
    public void setSets(List<SetConfigurationModel> sets) { this.sets = sets == null ? new ArrayList<>() : new ArrayList<>(sets); }
    public Integer getTotalDurationMinutes() { return sets.stream().mapToInt(SetConfigurationModel::getDurationMinutes).sum(); }
    @com.fasterxml.jackson.annotation.JsonIgnore public Integer getDurationMinutes() { return getTotalDurationMinutes(); }
    @com.fasterxml.jackson.annotation.JsonIgnore public void setDurationMinutes(Integer value) { resizeSets(sets.size(), value); }
    @com.fasterxml.jackson.annotation.JsonIgnore public Integer getSetCount() { return sets.size(); }
    @com.fasterxml.jackson.annotation.JsonIgnore public void setSetCount(Integer value) { resizeSets(value, getTotalDurationMinutes()); }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getIntention() { return intention; }
    public void setIntention(String intention) { this.intention = intention; }
    public List<SongSnapshot> getSongs() { return songs; }
    public void setSongs(List<SongSnapshot> songs) { this.songs = songs == null ? new ArrayList<>() : new ArrayList<>(songs); }
    private void resizeSets(int count, Integer total) {
        int safeCount = Math.max(1, Math.min(3, count)); int duration = total == null ? 60 : total;
        int base = Math.max(1, duration / safeCount); int remainder = Math.max(0, duration % safeCount);
        List<SetConfigurationModel> next = new ArrayList<>();
        for (int index = 0; index < safeCount; index++) next.add(new SetConfigurationModel(index + 1, base + (index < remainder ? 1 : 0), 15));
        sets = next;
    }

    @jakarta.persistence.Embeddable
    public static class SongSnapshot implements Serializable {
        @Column(name = "song_id", nullable = false)
        private UUID songId;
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
        @Column(name = "stage")
        private Integer stage;
        @Column(name = "set_number", nullable = false)
        private Integer setNumber;
        public SongSnapshot() { }
        public UUID getSongId() { return songId; }
        public void setSongId(UUID songId) { this.songId = songId; }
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
        public Integer getStage() { return stage; }
        public void setStage(Integer stage) { this.stage = stage; }
        public Integer getSetNumber() { return setNumber; }
        public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    }
}
