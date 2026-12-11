package com.fazpramim.repertoire.application;

import java.util.UUID;

public interface GuestSuggestionQuota {
    void reserve(UUID visitor, int globalLimit);
}
