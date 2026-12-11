package com.fazpramim.library.application;

import java.util.UUID;

public record LibrarySong(UUID songId, String title, String artist, String author, String genre,
                          Integer durationSeconds, Integer stage) { }
