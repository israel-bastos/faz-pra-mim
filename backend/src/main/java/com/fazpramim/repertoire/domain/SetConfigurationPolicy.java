package com.fazpramim.repertoire.domain;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class SetConfigurationPolicy {
    private SetConfigurationPolicy() { }

    public static void validate(List<SetConfiguration> sets) {
        if (sets == null || sets.isEmpty() || sets.size() > 3) {
            throw new IllegalArgumentException("INVALID_REPERTOIRE_OPTIONS");
        }
        for (int index = 0; index < sets.size(); index++) {
            SetConfiguration set = sets.get(index);
            if (set == null || set.setNumber() != index + 1 || set.durationMinutes() < 1
                    || set.durationMinutes() > 120 || set.targetSongCount() < 1) {
                throw new IllegalArgumentException("INVALID_REPERTOIRE_OPTIONS");
            }
        }
    }

    public static boolean isValid(List<SetConfiguration> sets) {
        try {
            validate(sets);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public static int totalDurationMinutes(List<SetConfiguration> sets) {
        validate(sets);
        return sets.stream().mapToInt(SetConfiguration::durationMinutes).sum();
    }

    public static boolean hasLibraryCapacity(List<SetConfiguration> sets, Collection<Integer> knownSongDurationsSeconds) {
        long available = knownSongDurationsSeconds == null ? 0 : knownSongDurationsSeconds.stream()
                .filter(Objects::nonNull).mapToLong(Integer::longValue).sum();
        return available > totalDurationMinutes(sets) * 60L;
    }

    public static boolean exceedsEachSet(List<SetConfiguration> sets, Map<Integer, ? extends Collection<Integer>> durationsBySet) {
        validate(sets);
        if (durationsBySet == null) return false;
        for (SetConfiguration set : sets) {
            Collection<Integer> durations = durationsBySet.get(set.setNumber());
            long knownDuration = durations == null ? 0 : durations.stream().filter(Objects::nonNull)
                    .mapToLong(Integer::longValue).sum();
            if (knownDuration <= set.durationMinutes() * 60L) return false;
        }
        return true;
    }
}
