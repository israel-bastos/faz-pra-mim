package com.fazpramim.library.application;

import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;

import java.util.List;

public interface MusicBrainzCatalog {
    List<MusicBrainzRecording> search(String title, String artist);
    MusicBrainzMetadata lookup(String recordingId);
}
