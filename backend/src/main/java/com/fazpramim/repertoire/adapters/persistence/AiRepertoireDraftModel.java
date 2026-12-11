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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "tb_ai_repertoire_drafts")
public class AiRepertoireDraftModel implements Serializable {
    @Id @GeneratedValue(strategy = GenerationType.AUTO)
    @Column(name = "draft_id", nullable = false)
    private UUID draftId;
    @Column(name = "account_id", nullable = false, unique = true)
    private UUID accountId;
    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes = 60;
    @Column(name = "set_count", nullable = false)
    private Integer setCount = 2;
    @Column(name = "show_genre", length = 120)
    private String genre;
    @Column(name = "notes", columnDefinition = "text")
    private String notes;
    @Column(name = "intention", columnDefinition = "text")
    private String intention;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_ai_repertoire_draft_songs", joinColumns = @JoinColumn(name = "draft_id", nullable = false))
    @OrderColumn(name = "position")
    private List<SongSelection> songs = new ArrayList<>();

    public AiRepertoireDraftModel() { }
    public UUID getDraftId() { return draftId; }
    public void setDraftId(UUID draftId) { this.draftId = draftId; }
    public UUID getAccountId() { return accountId; }
    public void setAccountId(UUID accountId) { this.accountId = accountId; }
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
    public List<SongSelection> getSongs() { return songs; }
    public void setSongs(List<SongSelection> songs) { this.songs = songs == null ? new ArrayList<>() : new ArrayList<>(songs); }

    @jakarta.persistence.Embeddable
    public static class SongSelection implements Serializable {
        @Column(name = "song_id", nullable = false) private UUID songId;
        @Column(name = "stage", nullable = false) private Integer stage;
        @Column(name = "set_number", nullable = false) private Integer setNumber;
        public SongSelection() { }
        public SongSelection(UUID songId, Integer stage, Integer setNumber) { this.songId = songId; this.stage = stage; this.setNumber = setNumber; }
        public UUID getSongId() { return songId; }
        public void setSongId(UUID songId) { this.songId = songId; }
        public Integer getStage() { return stage; }
        public void setStage(Integer stage) { this.stage = stage; }
        public Integer getSetNumber() { return setNumber; }
        public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    }
}
