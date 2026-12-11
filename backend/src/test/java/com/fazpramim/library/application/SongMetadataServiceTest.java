package com.fazpramim.library.application;

import com.fazpramim.library.adapters.persistence.SongModel;
import com.fazpramim.library.adapters.persistence.SongRepository;
import com.fazpramim.library.domain.MusicBrainzMetadata;
import com.fazpramim.library.domain.MusicBrainzRecording;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SongMetadataServiceTest {
    private SongRepository songs;
    private MusicBrainzCatalog catalog;
    private SongMetadataService service;

    @BeforeEach
    void setUp() {
        songs = mock(SongRepository.class);
        catalog = mock(MusicBrainzCatalog.class);
        service = new SongMetadataService(songs, catalog);
    }

    @Test
    void appliesConfirmedMetadataWithoutReplacingLibraryValues() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        String recordingId = "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11";
        SongModel song = song(songId, accountId, "Minha grafia", "Artista informado", null, "ForrÃ³", 201);
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(song));
        when(catalog.lookup(recordingId)).thenReturn(new MusicBrainzMetadata("TÃ­tulo do catÃ¡logo", "Compositor", "Sertanejo", 255));
        when(songs.save(song)).thenReturn(song);

        SongModel result = service.apply(accountId, songId, recordingId);

        assertEquals("Minha grafia", result.getTitle());
        assertEquals("Artista informado", result.getArtist());
        assertEquals("Compositor", result.getAuthor());
        assertEquals("ForrÃ³", result.getGenre());
        assertEquals(201, result.getDurationSeconds());
        assertEquals(recordingId, result.getMusicBrainzRecordingId());
        verify(songs).save(song);
    }

    @Test
    void doesNotLookUpRecordingsOutsideTheAuthenticatedAccount() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.apply(accountId, songId,
                "a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11"));

        verify(catalog, never()).lookup("a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11");
    }

    @Test
    void automaticallyLinksTheFirstRecordingWithMatchingTitleAndArtist() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        String firstMatchId = "first-matching-recording";
        SongModel song = song(songId, accountId, "Evidências", "Chitãozinho & Xororó", null, null, null);
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(song));
        when(catalog.search(song.getTitle(), song.getArtist())).thenReturn(List.of(
                new MusicBrainzRecording("wrong-artist", "Evidências", "Outro artista", null, 100),
                new MusicBrainzRecording(firstMatchId, "Evidencias", "CHITÃOZINHO & XORORÓ", 250, 98),
                new MusicBrainzRecording("later-match", "Evidências", "Chitãozinho & Xororó", 240, 97)));
        when(catalog.lookup(firstMatchId)).thenReturn(new MusicBrainzMetadata("Evidências", "Compositor", "Sertanejo", 250));
        when(songs.save(song)).thenReturn(song);

        Optional<SongModel> result = service.autoLinkFirstExactMatch(accountId, songId);

        assertEquals(firstMatchId, result.orElseThrow().getMusicBrainzRecordingId());
        assertEquals("Evidências", result.orElseThrow().getTitle());
        assertEquals("Chitãozinho & Xororó", result.orElseThrow().getArtist());
        assertEquals("Compositor", song.getAuthor());
        assertEquals("Sertanejo", song.getGenre());
        assertEquals(250, song.getDurationSeconds());
        verify(catalog).lookup(firstMatchId);
        verify(catalog, never()).lookup("later-match");
        verify(songs).save(song);
    }

    @Test
    void usesMusicBrainzTitleAndArtistForTxtImportedSongs() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        String recordingId = "txt-import-recording";
        SongModel song = song(songId, accountId, "Evidências", "Chitãozinho & Xororó", null, null, null);
        song.setMusicBrainzNamesAllowed(true);
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(song));
        when(catalog.search(song.getTitle(), song.getArtist())).thenReturn(List.of(
                new MusicBrainzRecording(recordingId, "EVIDENCIAS", "CHITÃOZINHO & XORORÓ", 240, 100)));
        when(catalog.lookup(recordingId)).thenReturn(new MusicBrainzMetadata("EVIDENCIAS", null, null, 240));
        when(songs.save(song)).thenReturn(song);

        Optional<SongModel> result = service.autoLinkFirstExactMatch(accountId, songId);

        assertEquals("EVIDENCIAS", result.orElseThrow().getTitle());
        assertEquals("CHITÃOZINHO & XORORÓ", result.orElseThrow().getArtist());
        assertEquals(recordingId, result.orElseThrow().getMusicBrainzRecordingId());
    }

    @Test
    void leavesSongUnchangedWhenNoExactTitleAndArtistMatchExists() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        SongModel song = song(songId, accountId, "Evidências", "Chitãozinho & Xororó", null, null, null);
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(song));
        when(catalog.search(song.getTitle(), song.getArtist())).thenReturn(List.of(
                new MusicBrainzRecording("different-recording", "Evidências", "Outro artista", null, 100)));

        Optional<SongModel> result = service.autoLinkFirstExactMatch(accountId, songId);

        assertEquals(Optional.empty(), result);
        assertEquals(null, song.getMusicBrainzRecordingId());
        verify(catalog, never()).lookup("different-recording");
        verify(songs, never()).save(song);
    }

    @Test
    void usesDurationFromTheSameSearchRecordingWhenLookupHasNoDuration() {
        UUID accountId = UUID.randomUUID();
        UUID songId = UUID.randomUUID();
        SongModel song = song(songId, accountId, "One", "U2", null, null, null);
        when(songs.findBySongIdAndAccountId(songId, accountId)).thenReturn(Optional.of(song));
        when(catalog.search("One", "U2")).thenReturn(List.of(
                new MusicBrainzRecording("one-recording", "One", "U2", 276, 100)));
        when(catalog.lookup("one-recording")).thenReturn(new MusicBrainzMetadata("One", null, null, null));
        when(songs.save(song)).thenReturn(song);

        assertEquals(276, service.autoLinkFirstExactMatch(accountId, songId).orElseThrow().getDurationSeconds());
    }

    private SongModel song(UUID songId, UUID accountId, String title, String artist, String author, String genre, Integer duration) {
        SongModel song = new SongModel();
        song.setSongId(songId);
        song.setAccountId(accountId);
        song.setTitle(title);
        song.setArtist(artist);
        song.setAuthor(author);
        song.setGenre(genre);
        song.setDurationSeconds(duration);
        return song;
    }
}
