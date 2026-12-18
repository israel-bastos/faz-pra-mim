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
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tb_ai_repertoire_draft_sets", joinColumns = @JoinColumn(name = "draft_id", nullable = false))
    @OrderColumn(name = "position")
    private List<SetConfigurationModel> sets = defaultSets();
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
    public List<SongSelection> getSongs() { return songs; }
    public void setSongs(List<SongSelection> songs) { this.songs = songs == null ? new ArrayList<>() : new ArrayList<>(songs); }

    private static List<SetConfigurationModel> defaultSets() {
        return new ArrayList<>(List.of(new SetConfigurationModel(1, 60, 15), new SetConfigurationModel(2, 60, 15)));
    }
    private void resizeSets(int count, Integer total) {
        int safeCount = Math.max(1, Math.min(3, count)); int duration = total == null ? 60 : total;
        int base = Math.max(1, duration / safeCount); int remainder = Math.max(0, duration % safeCount);
        List<SetConfigurationModel> next = new ArrayList<>();
        for (int index = 0; index < safeCount; index++) next.add(new SetConfigurationModel(index + 1, base + (index < remainder ? 1 : 0), 15));
        sets = next;
    }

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
