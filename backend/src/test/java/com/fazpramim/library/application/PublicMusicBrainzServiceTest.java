package com.fazpramim.library.application;

import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicMusicBrainzServiceTest {
    @Test
    void searchesAndLooksUpMetadataWithoutNeedingAnAccountOrSavingSongs() {
        MusicBrainzCatalog catalog = mock(MusicBrainzCatalog.class);
        String recordingId = "8f4e5a2c-49da-4e66-9a36-a7a195109d48";
        MusicBrainzRecording recording = new MusicBrainzRecording(recordingId, "Title", "Artist", 210, 100);
        MusicBrainzMetadata metadata = new MusicBrainzMetadata("Title", "Writer", "Rock", 210);
        when(catalog.search("Title", "Artist")).thenReturn(List.of(recording));
        when(catalog.lookup(recordingId)).thenReturn(metadata);
        PublicMusicBrainzService service = new PublicMusicBrainzService(catalog);

        assertEquals(List.of(recording), service.search("Title", "Artist"));
        assertEquals(metadata, service.lookup(recordingId));
        verify(catalog).search("Title", "Artist");
        verify(catalog).lookup(recordingId);
        verifyNoMoreInteractions(catalog);
    }

    @Test
    void rejectsBlankTitleOrArtistBeforeCallingTheCatalog() {
        MusicBrainzCatalog catalog = mock(MusicBrainzCatalog.class);
        PublicMusicBrainzService service = new PublicMusicBrainzService(catalog);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.search(" ", "Artist"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(catalog);
    }

    @Test
    void rejectsInvalidRecordingIdBeforeCallingTheCatalog() {
        MusicBrainzCatalog catalog = mock(MusicBrainzCatalog.class);
        PublicMusicBrainzService service = new PublicMusicBrainzService(catalog);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.lookup("invalid-id"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(catalog);
    }
}
