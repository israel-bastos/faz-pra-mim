package com.fazpramim.repertoire.adapters.persistence;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tb_saved_repertoires")
public class SavedRepertoireModel implements Serializable {
    @Id @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "repertoire_id", nullable = false)
    private UUID repertoireId;
    @Column(name = "account_id", nullable = false)
    private UUID accountId;
    @Column(name = "title", nullable = false, length = 100)
    private String title;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_saved_repertoire_sets", joinColumns = @JoinColumn(name = "repertoire_id", nullable = false))
    @OrderColumn(name = "position")
    private List<SetConfigurationModel> sets = new ArrayList<>();
    @Column(name = "show_genre", length = 120)
    private String genre;
    @Column(name = "notes", columnDefinition = "text")
    private String notes;
    @Column(name = "intention", columnDefinition = "text")
    private String intention;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_saved_repertoire_songs", joinColumns = @JoinColumn(name = "repertoire_id", nullable = false))
    @OrderColumn(name = "position")
    private List<RepertoireSnapshotModel.SongSnapshot> songs = new ArrayList<>();

    public SavedRepertoireModel() { }
    public UUID getRepertoireId() { return repertoireId; }
    public UUID getSnapshotId() { return repertoireId; }
    public void setRepertoireId(UUID repertoireId) { this.repertoireId = repertoireId; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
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
    public List<RepertoireSnapshotModel.SongSnapshot> getSongs() { return songs; }
    public void setSongs(List<RepertoireSnapshotModel.SongSnapshot> songs) { this.songs = songs == null ? new ArrayList<>() : new ArrayList<>(songs); }
    private void resizeSets(int count, Integer total) {
        int safeCount = Math.max(1, Math.min(3, count)); int duration = total == null ? 60 : total;
        int base = Math.max(1, duration / safeCount); int remainder = Math.max(0, duration % safeCount);
        List<SetConfigurationModel> next = new ArrayList<>();
        for (int index = 0; index < safeCount; index++) next.add(new SetConfigurationModel(index + 1, base + (index < remainder ? 1 : 0), 15));
        sets = next;
    }
}
