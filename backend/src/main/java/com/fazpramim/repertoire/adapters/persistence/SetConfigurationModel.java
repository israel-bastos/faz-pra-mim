package com.fazpramim.repertoire.adapters.persistence;

import com.fazpramim.repertoire.domain.SetConfiguration;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public class SetConfigurationModel implements Serializable {
    @Column(name = "set_number", nullable = false)
    private Integer setNumber;
    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;
    @Column(name = "target_song_count", nullable = false)
    private Integer targetSongCount;

    public SetConfigurationModel() { }
    public SetConfigurationModel(Integer setNumber, Integer durationMinutes, Integer targetSongCount) {
        this.setNumber = setNumber;
        this.durationMinutes = durationMinutes;
        this.targetSongCount = targetSongCount;
    }
    public static SetConfigurationModel from(SetConfiguration configuration) {
        return new SetConfigurationModel(configuration.setNumber(), configuration.durationMinutes(), configuration.targetSongCount());
    }
    public SetConfiguration toDomain() { return new SetConfiguration(setNumber, durationMinutes, targetSongCount); }
    public Integer getSetNumber() { return setNumber; }
    public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Integer getTargetSongCount() { return targetSongCount; }
    public void setTargetSongCount(Integer targetSongCount) { this.targetSongCount = targetSongCount; }
}
