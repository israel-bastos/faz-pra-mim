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
    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;
    @Column(name = "set_count", nullable = false)
    private Integer setCount;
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
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getSetCount() { return setCount; }
    public void setSetCount(Integer setCount) { this.setCount = setCount; }
    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getIntention() { return intention; }
    public void setIntention(String intention) { this.intention = intention; }
    public List<RepertoireSnapshotModel.SongSnapshot> getSongs() { return songs; }
    public void setSongs(List<RepertoireSnapshotModel.SongSnapshot> songs) { this.songs = songs == null ? new ArrayList<>() : new ArrayList<>(songs); }
}
