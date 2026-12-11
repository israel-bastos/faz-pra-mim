package com.fazpramim.library.application;

import java.util.List;
import java.util.UUID;

public interface LibrarySongQuery {
    List<LibrarySong> findOwned(UUID accountId, List<UUID> songIds);
    List<LibrarySong> findAllOwned(UUID accountId);
}
