package com.fazpramim.repertoire.application;

import com.fazpramim.repertoire.domain.SetConfiguration;
import com.fazpramim.repertoire.domain.SetConfigurationPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlannerOptionsTest {
    @Test
    void acceptsOneToThreeSetsWithWholeMinuteDurationsFromOneToOneHundredTwenty() {
        for (int count = 1; count <= 3; count++) {
            List<SetConfiguration> sets = java.util.stream.IntStream.rangeClosed(1, count)
                    .mapToObj(number -> new SetConfiguration(number, number == 1 ? 1 : 120, 15))
                    .toList();
            SetConfigurationPolicy.validate(sets);
        }
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of()));
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of(
                new SetConfiguration(1, 0, 15))));
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of(
                new SetConfiguration(1, 121, 15))));
    }

    @Test
    void requiresSequentialSetNumbersAndPositiveFlexibleSongTargets() {
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of(
                new SetConfiguration(2, 60, 15))));
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of(
                new SetConfiguration(1, 60, 0))));
        assertThrows(IllegalArgumentException.class, () -> SetConfigurationPolicy.validate(List.of(
                new SetConfiguration(1, 60, -1))));
        assertTrue(SetConfigurationPolicy.isValid(List.of(new SetConfiguration(1, 60, 1))));
    }

    @Test
    void derivesTotalDurationFromEverySet() {
        assertEquals(180, SetConfigurationPolicy.totalDurationMinutes(List.of(
                new SetConfiguration(1, 60, 15),
                new SetConfiguration(2, 30, 8),
                new SetConfiguration(3, 90, 23))));
    }
}
