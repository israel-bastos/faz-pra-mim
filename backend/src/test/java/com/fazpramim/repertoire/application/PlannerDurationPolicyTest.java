package com.fazpramim.repertoire.application;

import com.fazpramim.repertoire.domain.SetConfiguration;
import com.fazpramim.repertoire.domain.SetConfigurationPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlannerDurationPolicyTest {
    @Test
    void libraryMustHaveMoreKnownMusicThanTheConfiguredTotal() {
        List<SetConfiguration> sets = List.of(new SetConfiguration(1, 60, 15),
                new SetConfiguration(2, 30, 8), new SetConfiguration(3, 90, 23));
        assertFalse(SetConfigurationPolicy.hasLibraryCapacity(sets, List.of(7200)));
        assertFalse(SetConfigurationPolicy.hasLibraryCapacity(sets, List.of(10800)));
        assertTrue(SetConfigurationPolicy.hasLibraryCapacity(sets, List.of(10801)));
        assertTrue(SetConfigurationPolicy.hasLibraryCapacity(sets, java.util.Arrays.asList(10801, null)));
    }

    @Test
    void everySuggestedSetMustStrictlyExceedItsOwnKnownDurationTarget() {
        List<SetConfiguration> sets = List.of(new SetConfiguration(1, 60, 15),
                new SetConfiguration(2, 30, 8));
        assertFalse(SetConfigurationPolicy.exceedsEachSet(sets, Map.of(1, List.of(3600), 2, List.of(1801))));
        assertFalse(SetConfigurationPolicy.exceedsEachSet(sets, Map.of(1, List.of(3601), 2, List.of(1800))));
        assertTrue(SetConfigurationPolicy.exceedsEachSet(sets, Map.of(1, List.of(3601), 2, List.of(1801))));
        assertFalse(SetConfigurationPolicy.exceedsEachSet(sets, Map.of(1, List.of(3601), 2, List.of())));
    }
}
