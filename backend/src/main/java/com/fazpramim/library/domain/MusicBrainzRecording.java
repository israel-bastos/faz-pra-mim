package com.fazpramim.library.domain;

public record MusicBrainzRecording(String recordingId, String title, String artist, Integer durationSeconds, int score) { }
